package org.dromara.kinline.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.kinline.domain.GenAuditLog;
import org.dromara.kinline.domain.GenChangeRequest;
import org.dromara.kinline.domain.GenMember;
import org.dromara.kinline.domain.GenPerson;
import org.dromara.kinline.domain.bo.PersonForm;
import org.dromara.kinline.domain.vo.MembershipVo;
import org.dromara.kinline.domain.vo.MembershipVo.ChangeItem;
import org.dromara.kinline.domain.vo.MembershipVo.DiffLine;
import org.dromara.kinline.domain.vo.PersonVo;
import org.dromara.kinline.mapper.GenAuditLogMapper;
import org.dromara.kinline.mapper.GenChangeRequestMapper;
import org.dromara.kinline.mapper.GenMemberMapper;
import org.dromara.kinline.service.IGenealogyAdminService;
import org.springframework.beans.BeanUtils;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import static org.dromara.kinline.service.impl.GenealogyContext.APPROVED;
import static org.dromara.kinline.service.impl.GenealogyContext.CLAN;
import static org.dromara.kinline.service.impl.GenealogyContext.OWNER;
import static org.dromara.kinline.service.impl.GenealogyContext.SON_IN_LAW;
import static org.dromara.kinline.service.impl.GenealogyContext.SPOUSE;

/**
 * 小程序：加入家谱、资料修改申请与谱主审核。
 * <p>
 * 修改申请按「微批次」提交：一次可以改锚点人物的资料，并为他添加若干亲属。谱主通过后统一写入，
 * 写入走后台同一套校验（{@link IGenealogyAdminService#savePerson}），并记入修订日志。谱主自己提交的直接生效。
 */
@Service
@RequiredArgsConstructor
public class MembershipServiceImpl {

    private static final String PENDING = "pending";
    private static final String REJECTED = "rejected";
    private static final int MAX_ITEMS = 10;

    /** 族人可以提交修改的字段 */
    private static final Map<String, String> FIELD_LABELS = new LinkedHashMap<>();

    static {
        FIELD_LABELS.put("name", "姓名");
        FIELD_LABELS.put("siblingOrder", "同辈排行");
        FIELD_LABELS.put("birthLunarYear", "农历生辰");
        FIELD_LABELS.put("birthLunarMonth", "农历生辰");
        FIELD_LABELS.put("birthLunarDay", "农历生辰");
        FIELD_LABELS.put("birthLunarLeap", "农历生辰");
        FIELD_LABELS.put("birthText", "生辰备注");
        FIELD_LABELS.put("alive", "生存状态");
        FIELD_LABELS.put("deathText", "卒年");
        FIELD_LABELS.put("residence", "居住地");
        FIELD_LABELS.put("biography", "生平简介");
        FIELD_LABELS.put("maidenFatherName", "娘家父亲");
        FIELD_LABELS.put("maidenNativePlace", "娘家籍贯");
        FIELD_LABELS.put("childrenNote", "子女简述");
        FIELD_LABELS.put("sourceNote", "信息来源");
        FIELD_LABELS.put("pendingVerify", "待核实");
    }

    private static final Map<String, String> RELATION_LABELS = Map.of(
        "spouse", "配偶", "son", "儿子", "daughter", "女儿", "father", "父亲", "mother", "母亲");

    private final GenealogyContextLoader contextLoader;
    private final IGenealogyAdminService adminService;
    private final GenMemberMapper memberMapper;
    private final GenChangeRequestMapper changeRequestMapper;
    private final GenAuditLogMapper auditLogMapper;
    private final ObjectMapper objectMapper;

    // ================= 加入家谱 =================

    /** 认领候选：按本人姓名或父亲姓名搜索，排除已被认领的人 */
    public List<MembershipVo.Candidate> candidates(GenMember me, String keyword, boolean byFather) {
        String k = StrUtil.trim(keyword);
        if (StrUtil.length(k) < 2) {
            throw new ServiceException("请至少输入两个字");
        }
        GenealogyContext ctx = contextLoader.load();
        Set<Long> taken = takenPersonIds(ctx, me);
        return ctx.persons.stream()
            .filter(p -> !Boolean.FALSE.equals(p.getAlive()) && !taken.contains(p.getPersonId()))
            .filter(p -> {
                if (!byFather) {
                    return p.getName() != null && p.getName().contains(k);
                }
                Long father = ctx.parentOfGender(p.getPersonId(), "M");
                return father != null && ctx.nameOf(father).contains(k);
            })
            .limit(10)
            .map(p -> {
                Long father = ctx.parentOfGender(p.getPersonId(), "M");
                return new MembershipVo.Candidate(p.getPersonId(), p.getName(), p.getGeneration(), ctx.rankLabel(p),
                    father == null ? null : ctx.nameOf(father));
            }).toList();
    }

    /** 已认领或正在审核认领的人物 */
    private Set<Long> takenPersonIds(GenealogyContext ctx, GenMember me) {
        return memberMapper.selectList(Wrappers.<GenMember>lambdaQuery()
                .eq(GenMember::getGenealogyId, ctx.genealogy.getGenealogyId())
                .isNotNull(GenMember::getPersonId)
                .ne(GenMember::getMemberId, me.getMemberId()))
            .stream().map(GenMember::getPersonId).collect(Collectors.toSet());
    }

    private static void requireNotJoined(GenMember me) {
        if (APPROVED.equals(me.getJoinStatus())) {
            throw new ServiceException("你已经是家谱成员了");
        }
    }

    public void claim(GenMember me, MembershipVo.ClaimForm form) {
        requireNotJoined(me);
        GenealogyContext ctx = contextLoader.load();
        GenPerson p = ctx.byId.get(form.personId());
        if (p == null) {
            throw new ServiceException("人物不存在");
        }
        if (takenPersonIds(ctx, me).contains(p.getPersonId())) {
            throw new ServiceException("「" + p.getName() + "」已被认领或正在审核中，如有疑问请联系谱主");
        }
        me.setPersonId(p.getPersonId());
        me.setApplyType("claim");
        me.setApplyPayload(null);
        me.setJoinStatus(PENDING);
        if (StrUtil.isNotBlank(form.nickname())) {
            me.setNickname(StrUtil.maxLength(form.nickname().trim(), 30));
        }
        try {
            memberMapper.updateById(me);
        } catch (DuplicateKeyException e) {
            throw new ServiceException("「" + p.getName() + "」已被认领或正在审核中");
        }
    }

    public void applyCreate(GenMember me, MembershipVo.CreateForm form) {
        requireNotJoined(me);
        if (StrUtil.isBlank(form.name()) || form.name().trim().length() > 32) {
            throw new ServiceException("请填写你的姓名");
        }
        if (!"M".equals(form.gender()) && !"F".equals(form.gender())) {
            throw new ServiceException("请选择性别");
        }
        if (form.fatherId() == null && form.motherId() == null && form.spouseId() == null) {
            throw new ServiceException("请选择你在谱中的父亲、母亲或配偶");
        }
        GenealogyContext ctx = contextLoader.load();
        for (Long id : new Long[]{form.fatherId(), form.motherId(), form.spouseId()}) {
            if (id != null && !ctx.byId.containsKey(id)) {
                throw new ServiceException("所选亲属不存在");
            }
        }
        try {
            me.setApplyPayload(objectMapper.writeValueAsString(form));
        } catch (Exception e) {
            throw new ServiceException("申请内容有误");
        }
        me.setApplyType("create");
        me.setPersonId(null);
        me.setJoinStatus(PENDING);
        if (StrUtil.isNotBlank(form.nickname())) {
            me.setNickname(StrUtil.maxLength(form.nickname().trim(), 30));
        }
        memberMapper.updateById(me);
        // updateById 默认跳过 null，显式清掉之前认领的人物
        memberMapper.update(null, Wrappers.<GenMember>lambdaUpdate()
            .set(GenMember::getPersonId, null).eq(GenMember::getMemberId, me.getMemberId()));
    }

    public MembershipVo.JoinStatus joinStatus(GenMember me) {
        GenealogyContext ctx = contextLoader.load();
        String applicant = me.getNickname();
        String identity = null;
        if ("claim".equals(me.getApplyType()) && me.getPersonId() != null && ctx.byId.containsKey(me.getPersonId())) {
            GenPerson p = ctx.byId.get(me.getPersonId());
            applicant = p.getName();
            identity = identityText(ctx, p);
        } else if ("create".equals(me.getApplyType())) {
            MembershipVo.CreateForm f = readCreate(me);
            if (f != null) {
                applicant = f.name();
                identity = "申请建档 · " + relativesText(ctx, f);
            }
        }
        String owner = memberMapper.selectList(Wrappers.<GenMember>lambdaQuery()
                .eq(GenMember::getGenealogyId, ctx.genealogy.getGenealogyId()).eq(GenMember::getRole, OWNER))
            .stream().map(m -> m.getPersonId() == null ? m.getNickname() : ctx.nameOf(m.getPersonId()))
            .filter(Objects::nonNull).findFirst().orElse(null);
        return new MembershipVo.JoinStatus(me.getJoinStatus(), me.getApplyType(), me.getNickname(), applicant,
            identity, fmt(me.getUpdateTime() != null ? me.getUpdateTime() : me.getCreateTime()), owner,
            ctx.genealogy.getName());
    }

    private static String identityText(GenealogyContext ctx, GenPerson p) {
        Long father = ctx.parentOfGender(p.getPersonId(), "M");
        String gen = GenealogyContext.genText(p.getGeneration());
        return father != null ? gen + " · 父 " + ctx.nameOf(father) : gen + " · " + ctx.rankLabel(p);
    }

    private static String relativesText(GenealogyContext ctx, MembershipVo.CreateForm f) {
        List<String> parts = new ArrayList<>();
        if (f.fatherId() != null) {
            parts.add("父 " + ctx.nameOf(f.fatherId()));
        }
        if (f.motherId() != null) {
            parts.add("母 " + ctx.nameOf(f.motherId()));
        }
        if (f.spouseId() != null) {
            parts.add("配偶 " + ctx.nameOf(f.spouseId()));
        }
        return String.join(" · ", parts);
    }

    private MembershipVo.CreateForm readCreate(GenMember m) {
        try {
            return m.getApplyPayload() == null ? null : objectMapper.readValue(m.getApplyPayload(), MembershipVo.CreateForm.class);
        } catch (Exception e) {
            return null;
        }
    }

    // ================= 资料修改申请 =================

    @Transactional(rollbackFor = Exception.class)
    public MembershipVo.SubmitResult submitChange(GenMember me, MembershipVo.ChangeForm form) {
        GenealogyContext ctx = contextLoader.load();
        GenPerson anchor = ctx.byId.get(form.anchorPersonId());
        if (anchor == null) {
            throw new ServiceException("人物不存在");
        }
        List<ChangeItem> items = form.items() == null ? List.of() : form.items();
        if (items.isEmpty() || items.size() > MAX_ITEMS) {
            throw new ServiceException("一次最多提交 " + MAX_ITEMS + " 项修改");
        }
        PersonVo anchorVo = ctx.toVo(anchor);
        List<ChangeItem> normalized = new ArrayList<>();
        for (ChangeItem item : items) {
            normalized.add(normalize(anchor, anchorVo, item));
        }
        GenChangeRequest req = new GenChangeRequest();
        req.setGenealogyId(ctx.genealogy.getGenealogyId());
        req.setAnchorPersonId(anchor.getPersonId());
        req.setSubmitterMemberId(me.getMemberId());
        req.setStatus(PENDING);
        try {
            req.setPayload(objectMapper.writeValueAsString(new MembershipVo.ChangePayload(normalized)));
        } catch (Exception e) {
            throw new ServiceException("修改内容有误");
        }
        changeRequestMapper.insert(req);
        // 谱主自己提交的直接生效
        if (OWNER.equals(me.getRole())) {
            applyChange(me, req, true, null);
            return new MembershipVo.SubmitResult(req.getRequestId(), true);
        }
        return new MembershipVo.SubmitResult(req.getRequestId(), false);
    }

    /** 校验一条修改，并整理成要存下来的形式 */
    private ChangeItem normalize(GenPerson anchor, PersonVo anchorVo, ChangeItem item) {
        Map<String, Object> fields = item.fields() == null ? Map.of() : item.fields();
        if ("update".equals(item.op())) {
            Map<String, Object> clean = new LinkedHashMap<>();
            Map<String, Object> before = new LinkedHashMap<>();
            Map<String, Object> current = objectMapper.convertValue(anchorVo, Map.class);
            fields.forEach((k, v) -> {
                if (!FIELD_LABELS.containsKey(k)) {
                    return;
                }
                Object old = current.get(k);
                if (!Objects.equals(String.valueOf(old), String.valueOf(v))) {
                    clean.put(k, v);
                    before.put(k, old);
                }
            });
            if (clean.isEmpty()) {
                throw new ServiceException("没有需要修改的内容");
            }
            return new ChangeItem("update", null, clean, before);
        }
        if (!"add".equals(item.op()) || !RELATION_LABELS.containsKey(item.relation())) {
            throw new ServiceException("不支持的修改类型");
        }
        Object name = fields.get("name");
        if (name == null || StrUtil.isBlank(name.toString()) || name.toString().trim().length() > 32) {
            throw new ServiceException("请填写" + RELATION_LABELS.get(item.relation()) + "的姓名");
        }
        String relation = item.relation();
        boolean anchorClan = CLAN.equals(anchor.getMemberType());
        switch (relation) {
            case "spouse" -> {
                if (!anchorClan) {
                    throw new ServiceException("嫁入的配偶不能再添加配偶");
                }
            }
            case "son", "daughter" -> {
                if (anchorClan && "F".equals(anchor.getGender())) {
                    throw new ServiceException("女儿入谱一代，她的子女不入谱，请在她的资料里填写「子女简述」");
                }
                if (!anchorClan && !"F".equals(anchor.getGender())) {
                    throw new ServiceException("请在本宗人物下添加子女");
                }
            }
            case "father", "mother" -> {
                if (!anchorClan) {
                    throw new ServiceException("嫁入配偶的父母只记录在娘家信息里");
                }
                if (anchor.getGeneration() == null || anchor.getGeneration() <= 1) {
                    throw new ServiceException("第一世之上暂不支持添加");
                }
                boolean has = "father".equals(relation) ? anchorVo.getFatherId() != null : anchorVo.getMotherId() != null;
                if (has) {
                    throw new ServiceException("已记录" + RELATION_LABELS.get(relation) + "，如有错误请修改其资料");
                }
            }
            default -> throw new ServiceException("不支持的亲属关系");
        }
        Map<String, Object> clean = new LinkedHashMap<>();
        fields.forEach((k, v) -> {
            if (FIELD_LABELS.containsKey(k) || "motherId".equals(k)) {
                clean.put(k, v);
            }
        });
        clean.put("name", name.toString().trim());
        return new ChangeItem("add", relation, clean, null);
    }

    public List<MembershipVo.ChangeSummary> myChanges(GenMember me) {
        GenealogyContext ctx = contextLoader.load();
        return changeRequestMapper.selectList(Wrappers.<GenChangeRequest>lambdaQuery()
                .eq(GenChangeRequest::getSubmitterMemberId, me.getMemberId())
                .orderByDesc(GenChangeRequest::getCreateTime).last("limit 30"))
            .stream().map(r -> summarize(ctx, r, Map.of())).toList();
    }

    // ================= 谱主审核 =================

    private static void requireOwner(GenMember me) {
        if (!OWNER.equals(me.getRole())) {
            throw new ServiceException("只有谱主可以审核");
        }
    }

    public MembershipVo.AuditOverview auditOverview(GenMember me) {
        requireOwner(me);
        GenealogyContext ctx = contextLoader.load();
        Long gid = ctx.genealogy.getGenealogyId();
        Map<Long, GenMember> members = memberMapper.selectList(Wrappers.<GenMember>lambdaQuery().eq(GenMember::getGenealogyId, gid))
            .stream().collect(Collectors.toMap(GenMember::getMemberId, m -> m));

        List<MembershipVo.JoinRequest> joins = members.values().stream()
            .filter(m -> PENDING.equals(m.getJoinStatus()))
            .sorted((a, b) -> compareDate(a.getUpdateTime(), b.getUpdateTime()))
            .map(m -> {
                List<DiffLine> lines = new ArrayList<>();
                if ("claim".equals(m.getApplyType()) && m.getPersonId() != null && ctx.byId.containsKey(m.getPersonId())) {
                    GenPerson p = ctx.byId.get(m.getPersonId());
                    lines.add(new DiffLine("认领身份", null, p.getName() + " · " + identityText(ctx, p)));
                } else {
                    MembershipVo.CreateForm f = readCreate(m);
                    if (f != null) {
                        lines.add(new DiffLine("申请人姓名", null, f.name() + ("M".equals(f.gender()) ? "（男）" : "（女）")));
                        lines.add(new DiffLine("指定亲属", null, relativesText(ctx, f)));
                        if (StrUtil.isNotBlank(f.note())) {
                            lines.add(new DiffLine("说明", null, f.note()));
                        }
                    }
                }
                return new MembershipVo.JoinRequest(m.getMemberId(), StrUtil.blankToDefault(m.getNickname(), "微信用户"),
                    m.getApplyType(), lines, fmt(m.getUpdateTime() != null ? m.getUpdateTime() : m.getCreateTime()));
            }).toList();

        List<MembershipVo.ChangeSummary> changes = changeRequestMapper.selectList(Wrappers.<GenChangeRequest>lambdaQuery()
                .eq(GenChangeRequest::getGenealogyId, gid).eq(GenChangeRequest::getStatus, PENDING)
                .orderByAsc(GenChangeRequest::getCreateTime))
            .stream().map(r -> summarize(ctx, r, members)).toList();

        Date today = Date.from(LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant());
        long processed = changeRequestMapper.selectCount(Wrappers.<GenChangeRequest>lambdaQuery()
            .eq(GenChangeRequest::getGenealogyId, gid).ne(GenChangeRequest::getStatus, PENDING)
            .ge(GenChangeRequest::getReviewedTime, today))
            + auditLogMapper.selectCount(Wrappers.<GenAuditLog>lambdaQuery()
            .eq(GenAuditLog::getGenealogyId, gid).eq(GenAuditLog::getTargetTable, "gen_member")
            .ge(GenAuditLog::getCreateTime, today));
        return new MembershipVo.AuditOverview(joins.size() + changes.size(), processed, joins, changes);
    }

    private static int compareDate(Date a, Date b) {
        if (a == null || b == null) {
            return a == null ? (b == null ? 0 : -1) : 1;
        }
        return a.compareTo(b);
    }

    @Transactional(rollbackFor = Exception.class)
    public void reviewJoin(GenMember owner, Long memberId, MembershipVo.ReviewForm form) {
        requireOwner(owner);
        GenMember m = memberMapper.selectById(memberId);
        if (m == null || !Objects.equals(m.getGenealogyId(), owner.getGenealogyId()) || !PENDING.equals(m.getJoinStatus())) {
            throw new ServiceException("申请不存在或已处理");
        }
        if (form.approve()) {
            if ("create".equals(m.getApplyType())) {
                MembershipVo.CreateForm f = readCreate(m);
                if (f == null) {
                    throw new ServiceException("申请内容损坏，请驳回后让对方重新申请");
                }
                m.setPersonId(createFromApplication(f));
            }
            m.setJoinStatus(APPROVED);
            memberMapper.updateById(m);
        } else {
            memberMapper.update(null, Wrappers.<GenMember>lambdaUpdate()
                .set(GenMember::getJoinStatus, REJECTED).set(GenMember::getPersonId, null)
                .eq(GenMember::getMemberId, memberId));
        }
        log(owner, "gen_member", memberId, form.approve() ? "approve" : "reject", null,
            Map.of("applyType", StrUtil.nullToEmpty(m.getApplyType()), "comment", StrUtil.nullToEmpty(form.comment())), null);
    }

    /** 「谱中暂无我」通过后建档：选了父母就作为子女入谱，只选了配偶就作为嫁入配偶 / 女婿 */
    private Long createFromApplication(MembershipVo.CreateForm f) {
        GenealogyContext ctx = contextLoader.load();
        PersonForm pf = new PersonForm();
        pf.setName(f.name().trim());
        pf.setGender(f.gender());
        pf.setBirthLunarYear(f.birthLunarYear());
        pf.setBirthLunarMonth(f.birthLunarMonth());
        pf.setBirthLunarDay(f.birthLunarDay());
        pf.setAlive(true);
        pf.setSourceNote("本人申请");
        if (f.fatherId() != null || f.motherId() != null) {
            GenPerson parent = ctx.byId.get(f.fatherId() != null ? f.fatherId() : f.motherId());
            pf.setMemberType(CLAN);
            pf.setGeneration(parent.getGeneration() + 1);
            pf.setFatherId(f.fatherId());
            pf.setMotherId(f.motherId());
            pf.setSiblingOrder(nextSiblingOrder(ctx, f.fatherId() != null ? f.fatherId() : f.motherId()));
        } else {
            GenPerson spouse = ctx.byId.get(f.spouseId());
            pf.setMemberType("F".equals(spouse.getGender()) ? SON_IN_LAW : SPOUSE);
            pf.setGeneration(spouse.getGeneration());
            pf.setSpouseId(f.spouseId());
        }
        Long id = adminService.savePerson(pf);
        log(null, "gen_person", id, "insert", null, Map.of("name", pf.getName(), "source", "join"), null);
        return id;
    }

    @Transactional(rollbackFor = Exception.class)
    public void reviewChange(GenMember owner, Long requestId, MembershipVo.ReviewForm form) {
        requireOwner(owner);
        GenChangeRequest req = changeRequestMapper.selectById(requestId);
        if (req == null || !Objects.equals(req.getGenealogyId(), owner.getGenealogyId()) || !PENDING.equals(req.getStatus())) {
            throw new ServiceException("申请不存在或已处理");
        }
        applyChange(owner, req, form.approve(), form.comment());
    }

    private void applyChange(GenMember reviewer, GenChangeRequest req, boolean approve, String comment) {
        if (approve) {
            MembershipVo.ChangePayload payload = readPayload(req);
            for (ChangeItem item : payload.items()) {
                applyItem(reviewer, req, item);
            }
        }
        req.setStatus(approve ? APPROVED : REJECTED);
        req.setReviewerMemberId(reviewer.getMemberId());
        req.setReviewComment(StrUtil.maxLength(StrUtil.nullToEmpty(comment), 200));
        req.setReviewedTime(new Date());
        changeRequestMapper.updateById(req);
    }

    private void applyItem(GenMember reviewer, GenChangeRequest req, ChangeItem item) {
        Long anchorId = req.getAnchorPersonId();
        PersonVo anchor = adminService.getPerson(anchorId);
        if ("update".equals(item.op())) {
            PersonForm form = toForm(anchor);
            merge(form, item.fields());
            adminService.savePerson(form);
            log(reviewer, "gen_person", anchorId, "update", item.before(), item.fields(), req.getRequestId());
            return;
        }
        GenealogyContext ctx = contextLoader.load();
        PersonForm pf = new PersonForm();
        merge(pf, item.fields());
        pf.setAlive(pf.getAlive() == null || pf.getAlive());
        switch (item.relation()) {
            case "spouse" -> {
                pf.setGender("M".equals(anchor.getGender()) ? "F" : "M");
                pf.setMemberType("F".equals(anchor.getGender()) ? SON_IN_LAW : SPOUSE);
                pf.setGeneration(anchor.getGeneration());
                pf.setSiblingOrder(null);
                pf.setSpouseId(anchorId);
            }
            case "son", "daughter" -> {
                pf.setGender("son".equals(item.relation()) ? "M" : "F");
                pf.setMemberType(CLAN);
                pf.setGeneration(anchor.getGeneration() + 1);
                if (CLAN.equals(anchor.getMemberType())) {
                    pf.setFatherId(anchorId);
                    Object mother = item.fields().get("motherId");
                    List<Long> spouses = ctx.spousesOf.getOrDefault(anchorId, List.of());
                    pf.setMotherId(mother != null && StrUtil.isNotBlank(mother.toString()) ? Long.valueOf(mother.toString())
                        : spouses.size() == 1 ? spouses.get(0) : null);
                } else {
                    // 锚点是嫁入的母亲：父亲为她的本宗丈夫
                    pf.setMotherId(anchorId);
                    pf.setFatherId(ctx.spousesOf.getOrDefault(anchorId, List.of()).stream()
                        .filter(s -> ctx.byId.containsKey(s) && CLAN.equals(ctx.byId.get(s).getMemberType()))
                        .findFirst().orElse(null));
                }
                if (pf.getSiblingOrder() == null) {
                    pf.setSiblingOrder(nextSiblingOrder(ctx, pf.getFatherId() != null ? pf.getFatherId() : anchorId));
                }
            }
            case "father" -> {
                pf.setGender("M");
                pf.setMemberType(CLAN);
                pf.setGeneration(anchor.getGeneration() - 1);
            }
            case "mother" -> {
                pf.setGender("F");
                pf.setMemberType(SPOUSE);
                pf.setGeneration(anchor.getGeneration() - 1);
                pf.setSiblingOrder(null);
                pf.setSpouseId(anchor.getFatherId());
            }
            default -> throw new ServiceException("不支持的亲属关系");
        }
        if (pf.getSourceNote() == null) {
            pf.setSourceNote("族人补录");
        }
        Long newId = adminService.savePerson(pf);
        if ("father".equals(item.relation()) || "mother".equals(item.relation())) {
            // 再把锚点人物挂到新父母名下
            PersonForm anchorForm = toForm(adminService.getPerson(anchorId));
            if ("father".equals(item.relation())) {
                anchorForm.setFatherId(newId);
            } else {
                anchorForm.setMotherId(newId);
            }
            adminService.savePerson(anchorForm);
        }
        log(reviewer, "gen_person", newId, "insert", null, item.fields(), req.getRequestId());
    }

    private static Integer nextSiblingOrder(GenealogyContext ctx, Long parentId) {
        return ctx.childrenOf.getOrDefault(parentId, List.of()).stream()
            .map(ctx.byId::get).filter(Objects::nonNull)
            .map(GenPerson::getSiblingOrder).filter(Objects::nonNull)
            .max(Integer::compare).orElse(0) + 1;
    }

    private static PersonForm toForm(PersonVo vo) {
        PersonForm f = new PersonForm();
        BeanUtils.copyProperties(vo, f);
        return f;
    }

    private void merge(PersonForm form, Map<String, Object> fields) {
        try {
            Map<String, Object> clean = new LinkedHashMap<>(fields);
            clean.remove("motherId");
            objectMapper.updateValue(form, clean);
        } catch (Exception e) {
            throw new ServiceException("修改内容格式有误");
        }
    }

    private MembershipVo.ChangePayload readPayload(GenChangeRequest r) {
        try {
            return objectMapper.readValue(r.getPayload(), MembershipVo.ChangePayload.class);
        } catch (Exception e) {
            throw new ServiceException("修改内容损坏");
        }
    }

    private void log(GenMember operator, String table, Long targetId, String action, Map<String, Object> before,
                     Map<String, Object> after, Long requestId) {
        GenAuditLog l = new GenAuditLog();
        l.setGenealogyId(operator != null ? operator.getGenealogyId() : contextLoader.requireGenealogy().getGenealogyId());
        l.setOperatorMemberId(operator == null ? null : operator.getMemberId());
        l.setTargetTable(table);
        l.setTargetId(targetId);
        l.setAction(action);
        try {
            l.setBeforeSnapshot(before == null ? null : objectMapper.writeValueAsString(before));
            l.setAfterSnapshot(after == null ? null : objectMapper.writeValueAsString(after));
        } catch (Exception ignored) {
            // 快照只用于追溯，序列化失败不影响主流程
        }
        l.setChangeRequestId(requestId);
        auditLogMapper.insert(l);
    }

    // ================= 摘要 =================

    private MembershipVo.ChangeSummary summarize(GenealogyContext ctx, GenChangeRequest r, Map<Long, GenMember> members) {
        GenPerson anchor = ctx.byId.get(r.getAnchorPersonId());
        String anchorText = anchor == null ? "（已删除的人物）"
            : anchor.getName() + "（" + GenealogyContext.genText(anchor.getGeneration()) + " · " + ctx.rankLabel(anchor) + "）";
        GenMember submitter = members.get(r.getSubmitterMemberId());
        String submitterName = submitter == null ? null
            : submitter.getPersonId() != null ? ctx.nameOf(submitter.getPersonId()) : submitter.getNickname();
        MembershipVo.ChangePayload payload;
        try {
            payload = readPayload(r);
        } catch (ServiceException e) {
            payload = new MembershipVo.ChangePayload(List.of());
        }
        List<DiffLine> lines = new ArrayList<>();
        int adds = 0;
        boolean updates = false;
        String note = null;
        for (ChangeItem item : payload.items()) {
            if ("update".equals(item.op())) {
                updates = true;
                lines.addAll(updateLines(item));
                if (item.fields().containsKey("sourceNote")) {
                    note = String.valueOf(item.fields().get("sourceNote"));
                }
            } else {
                adds++;
                Map<String, Object> f = item.fields();
                String birth = f.get("birthLunarYear") != null ? "生于 " + f.get("birthLunarYear") + " 年" : "";
                lines.add(new DiffLine(RELATION_LABELS.getOrDefault(item.relation(), item.relation()), null,
                    f.get("name") + (birth.isEmpty() ? "" : " · " + birth)));
            }
        }
        String title = updates && adds == 0 ? "修改资料" : !updates ? "新增亲属 " + adds + " 人" : "修改资料并新增亲属 " + adds + " 人";
        return new MembershipVo.ChangeSummary(r.getRequestId(), r.getAnchorPersonId(), anchorText, submitterName, title,
            lines, note, r.getStatus(), r.getReviewComment(), fmt(r.getCreateTime()));
    }

    private static List<DiffLine> updateLines(ChangeItem item) {
        Map<String, Object> after = item.fields();
        Map<String, Object> before = item.before() == null ? Map.of() : item.before();
        List<DiffLine> lines = new ArrayList<>();
        boolean lunarDone = false;
        for (String k : after.keySet()) {
            String label = FIELD_LABELS.get(k);
            if ("农历生辰".equals(label)) {
                if (lunarDone) {
                    continue;
                }
                lunarDone = true;
                lines.add(new DiffLine(label, lunar(before, before), lunar(after, before)));
                continue;
            }
            if ("sourceNote".equals(k)) {
                continue;
            }
            lines.add(new DiffLine(label, display(k, before.get(k)), display(k, after.get(k))));
        }
        return lines;
    }

    /** 拼出「1952 年二月十九」，没改的部分取原值 */
    private static String lunar(Map<String, Object> m, Map<String, Object> fallback) {
        Object y = m.containsKey("birthLunarYear") ? m.get("birthLunarYear") : fallback.get("birthLunarYear");
        Object mo = m.containsKey("birthLunarMonth") ? m.get("birthLunarMonth") : fallback.get("birthLunarMonth");
        Object d = m.containsKey("birthLunarDay") ? m.get("birthLunarDay") : fallback.get("birthLunarDay");
        if (y == null && mo == null) {
            return "未填写";
        }
        String md = "";
        if (mo != null && d != null) {
            try {
                md = AppServiceImpl.lunarMonthDay(Integer.parseInt(mo.toString()), Integer.parseInt(d.toString()));
            } catch (Exception e) {
                md = mo + "月" + d + "日";
            }
        }
        return (y == null ? "" : y + " 年") + md;
    }

    private static String display(String key, Object v) {
        if (v == null || StrUtil.isBlank(v.toString())) {
            return "未填写";
        }
        return switch (key) {
            case "alive" -> Boolean.parseBoolean(v.toString()) ? "在世" : "已故";
            case "pendingVerify" -> Boolean.parseBoolean(v.toString()) ? "是" : "否";
            default -> StrUtil.maxLength(v.toString(), 40);
        };
    }

    private static String fmt(Date d) {
        return d == null ? null : new SimpleDateFormat("yyyy-MM-dd HH:mm").format(d);
    }
}
