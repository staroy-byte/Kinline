package org.dromara.kinline.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.kinline.config.KinlineProperties;
import org.dromara.kinline.domain.GenChangeRequest;
import org.dromara.kinline.domain.GenGenealogy;
import org.dromara.kinline.domain.GenMember;
import org.dromara.kinline.domain.GenParentChild;
import org.dromara.kinline.domain.GenPerson;
import org.dromara.kinline.domain.GenUnion;
import org.dromara.kinline.domain.bo.PersonForm;
import org.dromara.kinline.domain.bo.PersonQuery;
import org.dromara.kinline.domain.vo.DashboardVo;
import org.dromara.kinline.domain.vo.PersonExportVo;
import org.dromara.kinline.domain.vo.PersonVo;
import org.dromara.kinline.mapper.GenChangeRequestMapper;
import org.dromara.kinline.mapper.GenGenealogyMapper;
import org.dromara.kinline.mapper.GenMemberMapper;
import org.dromara.kinline.mapper.GenParentChildMapper;
import org.dromara.kinline.mapper.GenPersonMapper;
import org.dromara.kinline.mapper.GenUnionMapper;
import org.dromara.kinline.service.IGenealogyAdminService;
import org.dromara.kinline.util.LunarBirthdayUtils;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import static org.dromara.kinline.service.impl.GenealogyContext.CLAN;
import static org.dromara.kinline.service.impl.GenealogyContext.SPOUSE;

@Service
@RequiredArgsConstructor
public class GenealogyAdminServiceImpl implements IGenealogyAdminService {

    private static final String PENDING = "pending";
    private static final int UPCOMING_DAYS = 7;

    private final GenGenealogyMapper genealogyMapper;
    private final GenPersonMapper personMapper;
    private final GenUnionMapper unionMapper;
    private final GenParentChildMapper parentChildMapper;
    private final GenMemberMapper memberMapper;
    private final GenChangeRequestMapper changeRequestMapper;
    private final KinlineProperties properties;
    private final GenealogyContextLoader contextLoader;

    // ---------------- 家谱 ----------------

    @Override
    public GenGenealogy currentGenealogy() {
        return contextLoader.currentGenealogy();
    }

    private GenGenealogy requireGenealogy() {
        return contextLoader.requireGenealogy();
    }

    @Override
    public void setCommentEnabled(boolean enabled) {
        GenGenealogy g = requireGenealogy();
        genealogyMapper.update(null, Wrappers.<GenGenealogy>lambdaUpdate()
            .set(GenGenealogy::getCommentEnabled, enabled)
            .eq(GenGenealogy::getGenealogyId, g.getGenealogyId()));
    }

    @Override
    public void updateGenealogy(org.dromara.kinline.domain.bo.GenealogyForm form) {
        GenealogyContext ctx = loadContext();
        if (StrUtil.isBlank(form.name()) || StrUtil.isBlank(form.surname())) {
            throw new ServiceException("姓氏和谱名不能为空");
        }
        if (form.founderPersonId() != null && !ctx.byId.containsKey(form.founderPersonId())) {
            throw new ServiceException("所选始祖不在本谱中");
        }
        genealogyMapper.update(null, Wrappers.<GenGenealogy>lambdaUpdate()
            .set(GenGenealogy::getSurname, form.surname().trim())
            .set(GenGenealogy::getName, form.name().trim())
            .set(GenGenealogy::getHallName, StrUtil.emptyToNull(StrUtil.trim(form.hallName())))
            .set(GenGenealogy::getAncestralHome, StrUtil.emptyToNull(StrUtil.trim(form.ancestralHome())))
            .set(GenGenealogy::getFounderPersonId, form.founderPersonId())
            .set(GenGenealogy::getPreface, StrUtil.emptyToNull(form.preface()))
            .set(GenGenealogy::getFamilyMotto, StrUtil.emptyToNull(form.familyMotto()))
            .set(GenGenealogy::getCommentEnabled, !Boolean.FALSE.equals(form.commentEnabled()))
            .eq(GenGenealogy::getGenealogyId, ctx.genealogy.getGenealogyId()));
    }

    private GenealogyContext loadContext() {
        return contextLoader.load();
    }

    // ---------------- 首页概览 ----------------

    @Override
    public DashboardVo dashboard() {
        GenealogyContext ctx = loadContext();
        GenGenealogy g = ctx.genealogy;
        List<GenPerson> persons = ctx.persons;
        DashboardVo vo = new DashboardVo();

        DashboardVo.GenealogyInfo info = new DashboardVo.GenealogyInfo();
        info.setGenealogyId(g.getGenealogyId());
        info.setName(g.getName());
        info.setHallName(g.getHallName());
        info.setAncestralHome(g.getAncestralHome());
        info.setCommentEnabled(!Boolean.FALSE.equals(g.getCommentEnabled()));
        if (g.getFounderPersonId() != null) {
            info.setFounderName(ctx.nameOf(g.getFounderPersonId()));
        }
        ctx.memberOf.values().stream()
            .filter(m -> GenealogyContext.OWNER.equals(m.getRole()))
            .findFirst()
            .map(m -> ctx.byId.get(m.getPersonId()))
            .ifPresent(p -> {
                info.setOwnerName(p.getName());
                info.setOwnerGeneration(p.getGeneration());
            });
        vo.setGenealogy(info);

        vo.setTotalPersons(persons.size());
        vo.setAliveCount(persons.stream().filter(p -> !Boolean.FALSE.equals(p.getAlive())).count());
        vo.setDeceasedCount(persons.size() - vo.getAliveCount());
        vo.setBoundMembers(ctx.memberOf.size());
        vo.setBoundRatio(vo.getAliveCount() == 0 ? 0
            : Math.round(vo.getBoundMembers() * 1000.0 / vo.getAliveCount()) / 10.0);

        vo.setPendingJoin(memberMapper.selectCount(Wrappers.<GenMember>lambdaQuery()
            .eq(GenMember::getGenealogyId, g.getGenealogyId()).eq(GenMember::getJoinStatus, PENDING)));
        vo.setPendingChange(changeRequestMapper.selectCount(Wrappers.<GenChangeRequest>lambdaQuery()
            .eq(GenChangeRequest::getGenealogyId, g.getGenealogyId()).eq(GenChangeRequest::getStatus, PENDING)));

        vo.setGenerations(generationCounts(persons));
        vo.setGenerationCount(vo.getGenerations().size());

        vo.setBloodMale(persons.stream().filter(p -> CLAN.equals(p.getMemberType()) && "M".equals(p.getGender())).count());
        vo.setDaughters(persons.stream().filter(p -> CLAN.equals(p.getMemberType()) && "F".equals(p.getGender())).count());
        vo.setSpouses(persons.stream().filter(p -> !CLAN.equals(p.getMemberType())).count());
        vo.setPendingVerify(persons.stream().filter(p -> Boolean.TRUE.equals(p.getPendingVerify())).count());

        vo.setUpcomingBirthdays(upcomingBirthdays(persons));
        vo.setRecentRequests(recentRequests(ctx));

        vo.setBirthdayCron(properties.getBirthdayReminder().getCron());
        vo.setWechatConfigured(StrUtil.isNotBlank(properties.getWechat().getAppId()));
        vo.setBirthdayTemplateConfigured(StrUtil.isNotBlank(properties.getWechat().getBirthdayTemplateId()));
        return vo;
    }

    private static List<DashboardVo.GenerationCount> generationCounts(List<GenPerson> persons) {
        Map<Integer, List<GenPerson>> byGen = persons.stream()
            .filter(p -> p.getGeneration() != null)
            .collect(Collectors.groupingBy(GenPerson::getGeneration, TreeMap::new, Collectors.toList()));
        List<DashboardVo.GenerationCount> list = new ArrayList<>();
        byGen.forEach((gen, ps) -> {
            DashboardVo.GenerationCount c = new DashboardVo.GenerationCount();
            c.setGeneration(gen);
            c.setTotal(ps.size());
            c.setAlive(ps.stream().filter(p -> !Boolean.FALSE.equals(p.getAlive())).count());
            list.add(c);
        });
        return list;
    }

    private static List<DashboardVo.UpcomingBirthday> upcomingBirthdays(List<GenPerson> persons) {
        LocalDate today = LocalDate.now();
        List<DashboardVo.UpcomingBirthday> list = new ArrayList<>();
        for (GenPerson p : persons) {
            if (Boolean.FALSE.equals(p.getAlive()) || Boolean.TRUE.equals(p.getBirthdayHidden())
                || p.getBirthLunarMonth() == null || p.getBirthLunarDay() == null) {
                continue;
            }
            LocalDate next = LunarBirthdayUtils.nextSolarBirthday(today, p.getBirthLunarMonth(), p.getBirthLunarDay());
            long days = ChronoUnit.DAYS.between(today, next);
            if (days >= UPCOMING_DAYS) {
                continue;
            }
            DashboardVo.UpcomingBirthday b = new DashboardVo.UpcomingBirthday();
            b.setPersonId(p.getPersonId());
            b.setName(p.getName());
            b.setGeneration(p.getGeneration() == null ? 0 : p.getGeneration());
            b.setLunarText(GenealogyContext.birthText(p));
            b.setSolarDate(Date.from(next.atStartOfDay(ZoneId.systemDefault()).toInstant()));
            b.setDaysLeft(days);
            list.add(b);
        }
        list.sort(Comparator.comparingLong(DashboardVo.UpcomingBirthday::getDaysLeft));
        return list;
    }

    private List<DashboardVo.RecentRequest> recentRequests(GenealogyContext ctx) {
        List<GenChangeRequest> requests = changeRequestMapper.selectList(Wrappers.<GenChangeRequest>lambdaQuery()
            .eq(GenChangeRequest::getGenealogyId, ctx.genealogy.getGenealogyId())
            .orderByDesc(GenChangeRequest::getCreateTime).last("limit 5"));
        if (requests.isEmpty()) {
            return List.of();
        }
        Map<Long, GenMember> members = memberMapper.selectList(Wrappers.<GenMember>lambdaQuery()
                .eq(GenMember::getGenealogyId, ctx.genealogy.getGenealogyId()))
            .stream().collect(Collectors.toMap(GenMember::getMemberId, m -> m));
        return requests.stream().map(r -> {
            DashboardVo.RecentRequest rr = new DashboardVo.RecentRequest();
            rr.setRequestId(r.getRequestId());
            GenMember m = members.get(r.getSubmitterMemberId());
            rr.setSubmitter(m == null ? "族人" : StrUtil.blankToDefault(m.getNickname(), "族人"));
            rr.setSummary(r.getAnchorPersonId() == null ? "提交资料修改"
                : "提交「" + ctx.nameOf(r.getAnchorPersonId()) + "」的资料修改");
            rr.setStatus(r.getStatus());
            rr.setCreateTime(r.getCreateTime());
            return rr;
        }).toList();
    }

    // ---------------- 人物 ----------------

    @Override
    public TableDataInfo<PersonVo> pagePersons(PersonQuery query, PageQuery pageQuery) {
        List<PersonVo> all = filterAndSort(loadContext(), query);
        int size = pageQuery.getPageSize() == null ? 10 : pageQuery.getPageSize();
        int page = pageQuery.getPageNum() == null ? 1 : pageQuery.getPageNum();
        int from = Math.min((page - 1) * size, all.size());
        TableDataInfo<PersonVo> data = TableDataInfo.build(all.subList(from, Math.min(from + size, all.size())));
        data.setTotal(all.size());
        return data;
    }

    private List<PersonVo> filterAndSort(GenealogyContext ctx, PersonQuery q) {
        Predicate<GenPerson> filter = p -> true;
        if (StrUtil.isNotBlank(q.getName())) {
            filter = filter.and(p -> p.getName() != null && p.getName().contains(q.getName().trim()));
        }
        if (q.getGeneration() != null) {
            filter = filter.and(p -> q.getGeneration().equals(p.getGeneration()));
        }
        if (StrUtil.isNotBlank(q.getMemberType())) {
            filter = filter.and(p -> q.getMemberType().equals(p.getMemberType()));
        }
        if (StrUtil.isNotBlank(q.getGender())) {
            filter = filter.and(p -> q.getGender().equals(p.getGender()));
        }
        if (q.getAlive() != null) {
            filter = filter.and(p -> q.getAlive() == !Boolean.FALSE.equals(p.getAlive()));
        }
        if (q.getBound() != null) {
            filter = filter.and(p -> q.getBound() == ctx.isBound(p.getPersonId()));
        }
        if (Boolean.TRUE.equals(q.getPendingVerify())) {
            filter = filter.and(p -> Boolean.TRUE.equals(p.getPendingVerify()));
        }
        // 同一世代内：按（本人或配偶的）排行排，配偶紧跟在本宗人物之后
        Comparator<GenPerson> order = Comparator
            .comparing(GenPerson::getGeneration, Comparator.nullsLast(Integer::compare))
            .thenComparing(p -> familyOrder(ctx, p), Comparator.nullsLast(Integer::compare))
            .thenComparing(p -> CLAN.equals(p.getMemberType()) ? 0 : 1)
            .thenComparing(GenPerson::getPersonId);
        return ctx.persons.stream().filter(filter).sorted(order).map(ctx::toVo).toList();
    }

    private static Integer familyOrder(GenealogyContext ctx, GenPerson p) {
        if (CLAN.equals(p.getMemberType())) {
            return p.getSiblingOrder();
        }
        return ctx.spousesOf.getOrDefault(p.getPersonId(), List.of()).stream()
            .map(ctx.byId::get).filter(Objects::nonNull)
            .map(GenPerson::getSiblingOrder).filter(Objects::nonNull)
            .findFirst().orElse(null);
    }

    @Override
    public Map<String, Object> personStats() {
        GenealogyContext ctx = loadContext();
        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("genealogyName", ctx.genealogy.getName());
        stats.put("total", ctx.persons.size());
        stats.put("generations", generationCounts(ctx.persons));
        stats.put("pendingVerify", ctx.persons.stream().filter(p -> Boolean.TRUE.equals(p.getPendingVerify())).count());
        stats.put("bound", ctx.memberOf.size());
        return stats;
    }

    @Override
    public List<PersonVo> personOptions(Integer generation) {
        GenealogyContext ctx = loadContext();
        return ctx.persons.stream()
            .filter(p -> generation == null || generation.equals(p.getGeneration()))
            .sorted(Comparator.comparing(GenPerson::getGeneration, Comparator.nullsLast(Integer::compare))
                .thenComparing(GenPerson::getPersonId))
            .map(ctx::toVo).toList();
    }

    @Override
    public PersonVo getPerson(Long personId) {
        GenealogyContext ctx = loadContext();
        GenPerson p = ctx.byId.get(personId);
        if (p == null) {
            throw new ServiceException("人物不存在");
        }
        return ctx.toVo(p);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long savePerson(PersonForm form) {
        GenealogyContext ctx = loadContext();
        Long gid = ctx.genealogy.getGenealogyId();
        validateRelations(ctx, form);

        Long personId = form.getPersonId();
        if (personId == null) {
            GenPerson p = new GenPerson();
            BeanUtils.copyProperties(form, p);
            p.setGenealogyId(gid);
            if (p.getAlive() == null) {
                p.setAlive(true);
            }
            personMapper.insert(p);
            personId = p.getPersonId();
        } else {
            if (!ctx.byId.containsKey(personId)) {
                throw new ServiceException("人物不存在");
            }
            // 显式 set 每个字段，表单清空的值也能写回 null
            LambdaUpdateWrapper<GenPerson> uw = Wrappers.<GenPerson>lambdaUpdate()
                .eq(GenPerson::getPersonId, personId)
                .set(GenPerson::getName, form.getName())
                .set(GenPerson::getGender, form.getGender())
                .set(GenPerson::getGeneration, form.getGeneration())
                .set(GenPerson::getSiblingOrder, form.getSiblingOrder())
                .set(GenPerson::getMemberType, form.getMemberType())
                .set(GenPerson::getBirthSolar, form.getBirthSolar())
                .set(GenPerson::getBirthLunarYear, form.getBirthLunarYear())
                .set(GenPerson::getBirthLunarMonth, form.getBirthLunarMonth())
                .set(GenPerson::getBirthLunarDay, form.getBirthLunarDay())
                .set(GenPerson::getBirthLunarLeap, Boolean.TRUE.equals(form.getBirthLunarLeap()))
                .set(GenPerson::getBirthText, StrUtil.emptyToNull(form.getBirthText()))
                .set(GenPerson::getAlive, !Boolean.FALSE.equals(form.getAlive()))
                .set(GenPerson::getDeathSolar, form.getDeathSolar())
                .set(GenPerson::getDeathText, StrUtil.emptyToNull(form.getDeathText()))
                .set(GenPerson::getMaidenFatherName, StrUtil.emptyToNull(form.getMaidenFatherName()))
                .set(GenPerson::getMaidenNativePlace, StrUtil.emptyToNull(form.getMaidenNativePlace()))
                .set(GenPerson::getChildrenNote, StrUtil.emptyToNull(form.getChildrenNote()))
                .set(GenPerson::getResidence, StrUtil.emptyToNull(form.getResidence()))
                .set(GenPerson::getBiography, StrUtil.emptyToNull(form.getBiography()))
                .set(GenPerson::getBirthdayHidden, Boolean.TRUE.equals(form.getBirthdayHidden()))
                .set(GenPerson::getSourceNote, StrUtil.emptyToNull(form.getSourceNote()))
                .set(GenPerson::getPendingVerify, Boolean.TRUE.equals(form.getPendingVerify()));
            personMapper.update(null, uw);
        }

        saveParents(ctx, gid, personId, form.getFatherId(), form.getMotherId());
        if (form.getSpouseId() != null) {
            ensureUnion(ctx, gid, personId, form.getSpouseId());
        }
        return personId;
    }

    private static void validateRelations(GenealogyContext ctx, PersonForm form) {
        Long self = form.getPersonId();
        checkRelative(ctx, self, form.getFatherId(), "父亲", "M", form.getGeneration() - 1);
        checkRelative(ctx, self, form.getMotherId(), "母亲", "F", form.getGeneration() - 1);
        checkRelative(ctx, self, form.getSpouseId(), "配偶", null, form.getGeneration());
        if (SPOUSE.equals(form.getMemberType()) && (form.getFatherId() != null || form.getMotherId() != null)) {
            throw new ServiceException("嫁入配偶不在谱内记父母，请填写娘家父亲姓名");
        }
    }

    private static void checkRelative(GenealogyContext ctx, Long self, Long relativeId, String role,
                                      String gender, int generation) {
        if (relativeId == null) {
            return;
        }
        if (relativeId.equals(self)) {
            throw new ServiceException(role + "不能是本人");
        }
        GenPerson r = ctx.byId.get(relativeId);
        if (r == null) {
            throw new ServiceException("所选" + role + "不存在");
        }
        if (gender != null && !gender.equals(r.getGender())) {
            throw new ServiceException("所选" + role + "性别不符");
        }
        if (!Objects.equals(r.getGeneration(), generation)) {
            throw new ServiceException("所选" + role + "应为第 " + generation + " 世");
        }
    }

    /** 按表单重设父母：表单里的父亲、母亲就是这个人的全部父母 */
    private void saveParents(GenealogyContext ctx, Long gid, Long childId, Long fatherId, Long motherId) {
        List<Long> current = ctx.parentsOf.getOrDefault(childId, List.of());
        List<Long> wanted = new ArrayList<>();
        if (fatherId != null) {
            wanted.add(fatherId);
        }
        if (motherId != null) {
            wanted.add(motherId);
        }
        if (current.size() == wanted.size() && current.containsAll(wanted)) {
            return;
        }
        parentChildMapper.delete(Wrappers.<GenParentChild>lambdaQuery()
            .eq(GenParentChild::getGenealogyId, gid).eq(GenParentChild::getChildId, childId));
        Long unionId = null;
        if (fatherId != null && motherId != null) {
            unionId = ensureUnion(ctx, gid, fatherId, motherId);
        }
        for (Long parentId : wanted) {
            GenParentChild link = new GenParentChild();
            link.setGenealogyId(gid);
            link.setParentId(parentId);
            link.setChildId(childId);
            link.setUnionId(unionId);
            link.setRelationType("birth");
            parentChildMapper.insert(link);
        }
    }

    /** 两人之间没有婚姻记录就新建一条，返回婚姻 ID */
    private Long ensureUnion(GenealogyContext ctx, Long gid, Long a, Long b) {
        GenUnion existing = unionMapper.selectOne(Wrappers.<GenUnion>lambdaQuery()
            .eq(GenUnion::getGenealogyId, gid)
            .and(w -> w.and(x -> x.eq(GenUnion::getPersonAId, a).eq(GenUnion::getPersonBId, b))
                .or(x -> x.eq(GenUnion::getPersonAId, b).eq(GenUnion::getPersonBId, a)))
            .last("limit 1"));
        if (existing != null) {
            return existing.getUnionId();
        }
        // 本宗人物放在 A 位
        GenPerson pa = ctx.byId.get(a);
        boolean aIsClan = pa != null && CLAN.equals(pa.getMemberType());
        Long clanId = aIsClan ? a : b;
        GenUnion u = new GenUnion();
        u.setGenealogyId(gid);
        u.setPersonAId(clanId);
        u.setPersonBId(aIsClan ? b : a);
        u.setUnionType(ctx.spousesOf.getOrDefault(clanId, List.of()).isEmpty() ? "primary" : "successor");
        u.setSeq(ctx.spousesOf.getOrDefault(clanId, List.of()).size() + 1);
        unionMapper.insert(u);
        return u.getUnionId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void removePersons(List<Long> personIds) {
        GenealogyContext ctx = loadContext();
        Long gid = ctx.genealogy.getGenealogyId();
        for (Long id : personIds) {
            GenPerson p = ctx.byId.get(id);
            if (p == null) {
                continue;
            }
            if (Objects.equals(ctx.genealogy.getFounderPersonId(), id)) {
                throw new ServiceException("「" + p.getName() + "」是始祖，不能删除");
            }
            if (!ctx.childrenOf.getOrDefault(id, List.of()).isEmpty()) {
                throw new ServiceException("「" + p.getName() + "」名下还有子女，请先处理子女");
            }
            if (ctx.isBound(id)) {
                throw new ServiceException("「" + p.getName() + "」已绑定微信成员，请先解除绑定");
            }
        }
        for (Long id : personIds) {
            parentChildMapper.delete(Wrappers.<GenParentChild>lambdaQuery()
                .eq(GenParentChild::getGenealogyId, gid).eq(GenParentChild::getChildId, id));
            unionMapper.delete(Wrappers.<GenUnion>lambdaQuery().eq(GenUnion::getGenealogyId, gid)
                .and(w -> w.eq(GenUnion::getPersonAId, id).or().eq(GenUnion::getPersonBId, id)));
            personMapper.deleteById(id);
        }
    }

    @Override
    public List<PersonExportVo> exportPersons(PersonQuery query) {
        return filterAndSort(loadContext(), query).stream().map(v -> {
            PersonExportVo e = new PersonExportVo();
            BeanUtils.copyProperties(v, e);
            e.setGender("M".equals(v.getGender()) ? "男" : "女");
            e.setMemberType(switch (StrUtil.nullToEmpty(v.getMemberType())) {
                case CLAN -> "本宗";
                case SPOUSE -> "嫁入配偶";
                case GenealogyContext.SON_IN_LAW -> "女婿";
                default -> v.getMemberType();
            });
            e.setStatus(Boolean.TRUE.equals(v.getPendingVerify()) ? "待核实"
                : (Boolean.FALSE.equals(v.getAlive()) ? "已故" : "在世"));
            return e;
        }).toList();
    }
}
