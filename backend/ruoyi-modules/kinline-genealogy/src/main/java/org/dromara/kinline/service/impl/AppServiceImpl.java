package org.dromara.kinline.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nlf.calendar.Lunar;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.kinline.app.AppStp;
import org.dromara.kinline.config.KinlineProperties;
import org.dromara.kinline.domain.GenBlessing;
import org.dromara.kinline.domain.GenChangeRequest;
import org.dromara.kinline.domain.GenGenealogy;
import org.dromara.kinline.domain.GenMember;
import org.dromara.kinline.domain.GenPerson;
import org.dromara.kinline.domain.GenPost;
import org.dromara.kinline.domain.vo.AppVo;
import org.dromara.kinline.domain.vo.PersonVo;
import org.dromara.kinline.mapper.GenBlessingMapper;
import org.dromara.kinline.mapper.GenChangeRequestMapper;
import org.dromara.kinline.mapper.GenMemberMapper;
import org.dromara.kinline.mapper.GenPersonMapper;
import org.dromara.kinline.mapper.GenPostMapper;
import org.dromara.kinline.util.LunarBirthdayUtils;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.time.Duration;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.dromara.kinline.service.impl.GenealogyContext.APPROVED;
import static org.dromara.kinline.service.impl.GenealogyContext.OWNER;

/**
 * 小程序端业务：登录、首页、族谱树、人物详情、个人设置。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AppServiceImpl {

    private static final int BIRTHDAY_DAYS = 30;
    private static final Pattern YEAR = Pattern.compile("(1[5-9]\\d{2}|20\\d{2})");

    private final GenealogyContextLoader contextLoader;
    private final GenMemberMapper memberMapper;
    private final GenPersonMapper personMapper;
    private final GenPostMapper postMapper;
    private final GenBlessingMapper blessingMapper;
    private final GenChangeRequestMapper changeRequestMapper;
    private final KinlineProperties properties;
    private final ObjectMapper objectMapper;
    private final BirthdayReminderServiceImpl reminderService;

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();

    // ---------------- 登录 ----------------

    /** 微信登录：用 wx.login 的 code 换 openid；第一次来的人建一条「未申请」的成员记录 */
    public AppVo.LoginResult wxLogin(String code) {
        KinlineProperties.Wechat wx = properties.getWechat();
        if (StrUtil.hasBlank(wx.getAppId(), wx.getAppSecret())) {
            throw new ServiceException("服务器还没有配置微信小程序 AppID / AppSecret");
        }
        if (StrUtil.isBlank(code)) {
            throw new ServiceException("缺少登录 code");
        }
        String url = "https://api.weixin.qq.com/sns/jscode2session?appid=" + enc(wx.getAppId())
            + "&secret=" + enc(wx.getAppSecret()) + "&js_code=" + enc(code) + "&grant_type=authorization_code";
        String openid;
        String unionid;
        try {
            HttpResponse<String> resp = http.send(HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(8)).GET().build(), HttpResponse.BodyHandlers.ofString());
            JsonNode node = objectMapper.readTree(resp.body());
            openid = node.path("openid").asText(null);
            unionid = node.path("unionid").asText(null);
            if (StrUtil.isBlank(openid)) {
                log.warn("jscode2session 失败：errcode={} errmsg={}", node.path("errcode").asText(), node.path("errmsg").asText());
                throw new ServiceException("微信登录失败，请重试");
            }
        } catch (ServiceException e) {
            throw e;
        } catch (Exception e) {
            log.warn("调用微信登录接口出错", e);
            throw new ServiceException("微信登录失败，请稍后重试");
        }
        GenGenealogy g = contextLoader.requireGenealogy();
        GenMember member = memberMapper.selectOne(Wrappers.<GenMember>lambdaQuery()
            .eq(GenMember::getGenealogyId, g.getGenealogyId()).eq(GenMember::getOpenid, openid));
        if (member == null) {
            member = new GenMember();
            member.setGenealogyId(g.getGenealogyId());
            member.setOpenid(openid);
            member.setUnionid(unionid);
            member.setRole("member");
            memberMapper.insert(member);
        }
        return login(member);
    }

    public List<AppVo.DevPerson> devPersons() {
        requireDevLogin();
        GenealogyContext ctx = contextLoader.load();
        return ctx.persons.stream()
            .sorted(Comparator.comparing(GenPerson::getGeneration, Comparator.nullsLast(Integer::compare))
                .thenComparing(GenPerson::getPersonId))
            .map(p -> new AppVo.DevPerson(p.getPersonId(), p.getName(), p.getGeneration(), ctx.rankLabel(p),
                !Boolean.FALSE.equals(p.getAlive())))
            .toList();
    }

    /** 开发登录：以某人的身份直接登录（自动建一条已通过的成员记录）；owner 为 true 时同时设为谱主 */
    public AppVo.LoginResult devLogin(Long personId, boolean owner) {
        requireDevLogin();
        GenealogyContext ctx = contextLoader.load();
        GenPerson person = ctx.byId.get(personId);
        if (person == null) {
            throw new ServiceException("人物不存在");
        }
        Long gid = ctx.genealogy.getGenealogyId();
        String openid = "dev_" + personId;
        GenMember member = memberMapper.selectOne(Wrappers.<GenMember>lambdaQuery()
            .eq(GenMember::getGenealogyId, gid).eq(GenMember::getOpenid, openid));
        if (member == null) {
            member = new GenMember();
            member.setGenealogyId(gid);
            member.setOpenid(openid);
            member.setNickname(person.getName());
            member.setPersonId(personId);
            member.setJoinStatus(APPROVED);
            member.setApplyType("claim");
        }
        member.setRole(owner ? OWNER : "member");
        if (member.getMemberId() == null) {
            memberMapper.insert(member);
        } else {
            memberMapper.updateById(member);
        }
        if (owner) {
            // 一部谱只有一位谱主
            memberMapper.update(null, Wrappers.<GenMember>lambdaUpdate()
                .set(GenMember::getRole, "member")
                .eq(GenMember::getGenealogyId, gid).eq(GenMember::getRole, OWNER)
                .ne(GenMember::getMemberId, member.getMemberId()));
        }
        return login(member);
    }

    private void requireDevLogin() {
        if (!properties.isDevLogin()) {
            throw new ServiceException("开发登录未开启");
        }
    }

    private AppVo.LoginResult login(GenMember member) {
        AppStp.LOGIC.login(member.getMemberId());
        return new AppVo.LoginResult(AppStp.LOGIC.getTokenValue(), member.getMemberId(), member.getJoinStatus());
    }

    private static String enc(String s) {
        return URLEncoder.encode(s, StandardCharsets.UTF_8);
    }

    // ---------------- 我的 ----------------

    public AppVo.Me me(GenMember member) {
        GenealogyContext ctx = contextLoader.load();
        boolean owner = OWNER.equals(member.getRole()) && APPROVED.equals(member.getJoinStatus());
        PersonVo person = member.getPersonId() != null && ctx.byId.containsKey(member.getPersonId())
            ? ctx.toVo(ctx.byId.get(member.getPersonId())) : null;
        long pending = 0;
        if (owner) {
            Long gid = ctx.genealogy.getGenealogyId();
            pending = memberMapper.selectCount(Wrappers.<GenMember>lambdaQuery()
                .eq(GenMember::getGenealogyId, gid).eq(GenMember::getJoinStatus, "pending"))
                + changeRequestMapper.selectCount(Wrappers.<GenChangeRequest>lambdaQuery()
                .eq(GenChangeRequest::getGenealogyId, gid).eq(GenChangeRequest::getStatus, "pending"));
        }
        String tpl = properties.getWechat().getBirthdayTemplateId();
        return new AppVo.Me(member.getMemberId(), member.getJoinStatus(), member.getRole(), owner,
            brief(ctx), person, pending, StrUtil.emptyToNull(tpl), reminderService.remaining(member));
    }

    /** 隐藏 / 公开我的生日（隐藏后不出现在「近期生日」，也不推送提醒） */
    public void setBirthdayHidden(GenMember member, boolean hidden) {
        if (member.getPersonId() == null) {
            throw new ServiceException("你还没有认领谱中的人物");
        }
        personMapper.update(null, Wrappers.<GenPerson>lambdaUpdate()
            .set(GenPerson::getBirthdayHidden, hidden)
            .eq(GenPerson::getPersonId, member.getPersonId()));
    }

    // ---------------- 首页 ----------------

    public AppVo.Home home(GenMember member) {
        GenealogyContext ctx = contextLoader.load();
        return new AppVo.Home(brief(ctx), upcomingBirthdays(ctx), latestNotices(ctx, 3));
    }

    private static AppVo.GenealogyBrief brief(GenealogyContext ctx) {
        GenGenealogy g = ctx.genealogy;
        long generations = ctx.persons.stream().map(GenPerson::getGeneration).filter(Objects::nonNull).distinct().count();
        long alive = ctx.persons.stream().filter(p -> !Boolean.FALSE.equals(p.getAlive())).count();
        return new AppVo.GenealogyBrief(g.getGenealogyId(), g.getName(), g.getHallName(), g.getAncestralHome(),
            ctx.persons.size(), (int) generations, alive);
    }

    private static List<AppVo.UpcomingBirthday> upcomingBirthdays(GenealogyContext ctx) {
        LocalDate today = LocalDate.now();
        List<AppVo.UpcomingBirthday> list = new ArrayList<>();
        for (GenPerson p : ctx.persons) {
            if (Boolean.FALSE.equals(p.getAlive()) || Boolean.TRUE.equals(p.getBirthdayHidden())
                || p.getBirthLunarMonth() == null || p.getBirthLunarDay() == null) {
                continue;
            }
            LocalDate next = LunarBirthdayUtils.nextSolarBirthday(today, p.getBirthLunarMonth(), p.getBirthLunarDay());
            long days = ChronoUnit.DAYS.between(today, next);
            if (days > BIRTHDAY_DAYS) {
                continue;
            }
            // 寿辰按民间习惯算虚岁：当年农历年 - 出生农历年 + 1
            Integer age = null;
            String milestone = null;
            if (p.getBirthLunarYear() != null) {
                int lunarYearOfNext = Lunar.fromDate(java.sql.Date.valueOf(next)).getYear();
                age = lunarYearOfNext - p.getBirthLunarYear() + 1;
                if (age >= 60 && age % 10 == 0) {
                    milestone = toChineseTens(age) + "大寿";
                }
            }
            list.add(new AppVo.UpcomingBirthday(p.getPersonId(), p.getName(),
                p.getGeneration() == null ? 0 : p.getGeneration(),
                lunarMonthDay(p.getBirthLunarMonth(), p.getBirthLunarDay()),
                next.toString(), days, age, milestone));
        }
        list.sort(Comparator.comparingLong(AppVo.UpcomingBirthday::daysLeft));
        return list;
    }

    private static String toChineseTens(int age) {
        String[] cn = {"", "十", "二十", "三十", "四十", "五十", "六十", "七十", "八十", "九十", "百"};
        int tens = age / 10;
        return tens < cn.length ? cn[tens] : String.valueOf(age);
    }

    static String lunarMonthDay(int month, int day) {
        // 用任意一个有该月该日的年份取中文写法
        Lunar l = Lunar.fromYmd(2023, month, Math.min(day, 29));
        String dayText = day == 30 ? "三十" : l.getDayInChinese();
        return l.getMonthInChinese() + "月" + dayText;
    }

    private List<AppVo.NoticeBrief> latestNotices(GenealogyContext ctx, int limit) {
        List<GenPost> posts = postMapper.selectList(Wrappers.<GenPost>lambdaQuery()
            .eq(GenPost::getGenealogyId, ctx.genealogy.getGenealogyId())
            .and(w -> w.isNull(GenPost::getAuditStatus).or().ne(GenPost::getAuditStatus, "rejected"))
            .orderByDesc(GenPost::getCreateTime).last("limit " + limit));
        if (posts.isEmpty()) {
            return List.of();
        }
        SimpleDateFormat fmt = new SimpleDateFormat("yyyy-MM-dd HH:mm");
        return posts.stream().map(p -> {
            String author = "谱主";
            if (p.getAuthorMemberId() != null) {
                GenMember m = memberMapper.selectById(p.getAuthorMemberId());
                if (m != null && m.getPersonId() != null) {
                    author = ctx.nameOf(m.getPersonId());
                }
            }
            String content = StrUtil.nullToEmpty(p.getContent());
            return new AppVo.NoticeBrief(p.getPostId(), p.getTitle(), StrUtil.maxLength(content, 60), author,
                p.getLikeCount() == null ? 0 : p.getLikeCount(), p.getCommentCount() == null ? 0 : p.getCommentCount(),
                p.getCreateTime() == null ? null : fmt.format(p.getCreateTime()));
        }).toList();
    }

    // ---------------- 族谱树 ----------------

    public AppVo.Tree tree(GenMember member) {
        GenealogyContext ctx = contextLoader.load();
        List<AppVo.TreeNode> nodes = ctx.persons.stream()
            .sorted(Comparator.comparing(GenPerson::getGeneration, Comparator.nullsLast(Integer::compare))
                .thenComparing(GenPerson::getSiblingOrder, Comparator.nullsLast(Integer::compare))
                .thenComparing(GenPerson::getPersonId))
            .map(p -> new AppVo.TreeNode(p.getPersonId(), p.getName(), p.getGender(), p.getGeneration(),
                p.getSiblingOrder(), p.getMemberType(), !Boolean.FALSE.equals(p.getAlive()), ctx.rankLabel(p),
                ctx.parentOfGender(p.getPersonId(), "M"), ctx.parentOfGender(p.getPersonId(), "F"),
                ctx.spousesOf.getOrDefault(p.getPersonId(), List.of()), Boolean.TRUE.equals(p.getPendingVerify()),
                // 隐藏生日的人连出生年也不给，称谓计算时长幼按排行判断
                Boolean.TRUE.equals(p.getBirthdayHidden()) ? null : p.getBirthLunarYear()))
            .toList();
        return new AppVo.Tree(brief(ctx), ctx.genealogy.getFounderPersonId(), member.getPersonId(), nodes);
    }

    // ---------------- 人物详情 ----------------

    public AppVo.PersonDetail personDetail(GenMember member, Long personId) {
        GenealogyContext ctx = contextLoader.load();
        GenPerson p = ctx.byId.get(personId);
        if (p == null) {
            throw new ServiceException("人物不存在");
        }
        boolean isMe = Objects.equals(member.getPersonId(), personId);
        boolean owner = OWNER.equals(member.getRole());
        PersonVo vo = ctx.toVo(p);
        // 隐藏了生日的在世人物：除本人和谱主外不返回生日
        boolean birthdayVisible = !Boolean.TRUE.equals(p.getBirthdayHidden()) || isMe || owner;
        if (!birthdayVisible) {
            vo.setBirthSolar(null);
            vo.setBirthLunarMonth(null);
            vo.setBirthLunarDay(null);
            vo.setBirthLunarLeap(null);
            vo.setLifeText(p.getBirthLunarYear() == null ? "生日未公开" : p.getBirthLunarYear() + " 年生");
        }
        // 小程序里不展示资料来源以外的后台字段
        vo.setUpdateTime(null);

        Integer birthYear = p.getBirthLunarYear();
        Integer deathYear = p.getDeathSolar() != null ? Integer.valueOf(new SimpleDateFormat("yyyy").format(p.getDeathSolar()))
            : findYear(p.getDeathText());
        Integer ageAtDeath = Boolean.FALSE.equals(p.getAlive()) && birthYear != null && deathYear != null
            ? deathYear - birthYear : null;

        List<AppVo.Relative> parents = ctx.parentsOf.getOrDefault(personId, List.of()).stream()
            .map(ctx.byId::get).filter(Objects::nonNull)
            .sorted(Comparator.comparing(GenPerson::getGender).reversed())
            .map(r -> relative(ctx, r)).toList();
        List<AppVo.Relative> spouses = ctx.spousesOf.getOrDefault(personId, List.of()).stream()
            .map(ctx.byId::get).filter(Objects::nonNull).map(r -> relative(ctx, r)).toList();
        List<AppVo.Relative> children = ctx.childrenOf.getOrDefault(personId, List.of()).stream()
            .map(ctx.byId::get).filter(Objects::nonNull)
            .sorted(Comparator.comparing(GenPerson::getSiblingOrder, Comparator.nullsLast(Integer::compare))
                .thenComparing(GenPerson::getPersonId))
            .map(r -> relative(ctx, r)).toList();

        AppVo.BlessingStats blessings = null;
        if (Boolean.FALSE.equals(p.getAlive())) {
            blessings = new AppVo.BlessingStats(countBlessing(personId, "flower"), countBlessing(personId, "lamp"),
                countBlessing(personId, "message"));
        }
        return new AppVo.PersonDetail(vo, isMe, isMe || owner, birthdayVisible,
            ganZhi(birthYear), ganZhi(deathYear), ageAtDeath, parents, spouses, children, blessings);
    }

    private static AppVo.Relative relative(GenealogyContext ctx, GenPerson r) {
        boolean alive = !Boolean.FALSE.equals(r.getAlive());
        return new AppVo.Relative(r.getPersonId(), r.getName(), ctx.rankLabel(r), alive,
            alive ? null : GenealogyContext.lifeText(r));
    }

    private long countBlessing(Long personId, String type) {
        return blessingMapper.selectCount(Wrappers.<GenBlessing>lambdaQuery()
            .eq(GenBlessing::getPersonId, personId).eq(GenBlessing::getBlessingType, type));
    }

    static Integer findYear(String text) {
        if (text == null) {
            return null;
        }
        Matcher m = YEAR.matcher(text);
        return m.find() ? Integer.valueOf(m.group(1)) : null;
    }

    /** 1908 → 戊申 */
    private static String ganZhi(Integer year) {
        if (year == null) {
            return null;
        }
        return Lunar.fromYmd(year, 6, 1).getYearInGanZhi();
    }
}
