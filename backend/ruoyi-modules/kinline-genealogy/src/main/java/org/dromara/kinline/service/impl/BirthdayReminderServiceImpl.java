package org.dromara.kinline.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.redis.utils.RedisUtils;
import org.dromara.kinline.app.WechatClient;
import org.dromara.kinline.config.KinlineProperties;
import org.dromara.kinline.domain.GenMember;
import org.dromara.kinline.domain.GenPerson;
import org.dromara.kinline.domain.GenReminderSub;
import org.dromara.kinline.mapper.GenReminderSubMapper;
import org.dromara.kinline.util.LunarBirthdayUtils;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 农历生日提醒：寿星的父母、祖父母、子女、孙辈中已加入家谱的族人，在生日前 N 天收到微信订阅消息。
 * <p>
 * 微信订阅消息是一次性的：族人每授权一次，可以收到一条。授权次数记在 gen_reminder_sub.remaining。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BirthdayReminderServiceImpl {

    private static final String SENT_KEY = "kinline:birthday:sent:";

    private final GenealogyContextLoader contextLoader;
    private final GenReminderSubMapper subMapper;
    private final WechatClient wechat;
    private final KinlineProperties properties;

    /** 一位收件人 */
    public record Recipient(Long memberId, Long personId, String name, String relation, int remaining) {
    }

    /** 某天要发出的一条生日提醒 */
    public record Reminder(Long personId, String name, String lunarText, String solarDate, int daysBefore,
                           List<Recipient> recipients) {
    }

    public record RunResult(int reminders, int sent, int skippedNoQuota, int skippedDuplicate, boolean dryRun) {
    }

    private String templateId() {
        return properties.getWechat().getBirthdayTemplateId();
    }

    // ---------------- 计划 ----------------

    public List<Reminder> plan(LocalDate date) {
        GenealogyContext ctx = contextLoader.load();
        Map<Long, Integer> quota = quota(ctx);
        List<Integer> daysBefore = properties.getBirthdayReminder().getDaysBefore();
        List<Reminder> list = new ArrayList<>();
        for (GenPerson p : ctx.persons) {
            if (Boolean.FALSE.equals(p.getAlive()) || Boolean.TRUE.equals(p.getBirthdayHidden())
                || p.getBirthLunarMonth() == null || p.getBirthLunarDay() == null) {
                continue;
            }
            LocalDate next = LunarBirthdayUtils.nextSolarBirthday(date, p.getBirthLunarMonth(), p.getBirthLunarDay());
            int days = (int) ChronoUnit.DAYS.between(date, next);
            if (!daysBefore.contains(days)) {
                continue;
            }
            List<Recipient> recipients = recipients(ctx, p).entrySet().stream()
                .map(e -> {
                    GenMember m = ctx.memberOf.get(e.getKey());
                    return new Recipient(m.getMemberId(), e.getKey(), ctx.nameOf(e.getKey()), e.getValue(),
                        quota.getOrDefault(m.getMemberId(), 0));
                }).toList();
            list.add(new Reminder(p.getPersonId(), p.getName(),
                AppServiceImpl.lunarMonthDay(p.getBirthLunarMonth(), p.getBirthLunarDay()), next.toString(), days, recipients));
        }
        return list;
    }

    /**
     * 收件人（已加入家谱的）→ 寿星是他的什么人。
     * 父母、祖父母收到「儿子 / 孙女」的生日；子女、孙辈收到「父亲 / 祖母」的生日。
     */
    private static Map<Long, String> recipients(GenealogyContext ctx, GenPerson p) {
        Map<Long, String> map = new LinkedHashMap<>();
        Long id = p.getPersonId();
        boolean male = "M".equals(p.getGender());
        for (Long parent : ctx.parentsOf.getOrDefault(id, List.of())) {
            map.putIfAbsent(parent, male ? "儿子" : "女儿");
            for (Long grand : ctx.parentsOf.getOrDefault(parent, List.of())) {
                map.putIfAbsent(grand, male ? "孙子" : "孙女");
            }
        }
        for (Long child : ctx.childrenOf.getOrDefault(id, List.of())) {
            map.putIfAbsent(child, male ? "父亲" : "母亲");
            for (Long grandChild : ctx.childrenOf.getOrDefault(child, List.of())) {
                map.putIfAbsent(grandChild, male ? "祖父" : "祖母");
            }
        }
        map.keySet().removeIf(pid -> !ctx.isBound(pid) || Objects.equals(pid, id));
        return map;
    }

    private Map<Long, Integer> quota(GenealogyContext ctx) {
        Map<Long, Integer> map = new LinkedHashMap<>();
        if (StrUtil.isBlank(templateId())) {
            return map;
        }
        subMapper.selectList(Wrappers.<GenReminderSub>lambdaQuery()
                .eq(GenReminderSub::getGenealogyId, ctx.genealogy.getGenealogyId())
                .eq(GenReminderSub::getTemplateId, templateId()))
            .forEach(s -> map.put(s.getMemberId(), s.getRemaining() == null ? 0 : s.getRemaining()));
        return map;
    }

    // ---------------- 发送 ----------------

    public RunResult run(LocalDate date) {
        List<Reminder> plan = plan(date);
        boolean dryRun = !wechat.configured() || StrUtil.isBlank(templateId());
        int sent = 0;
        int noQuota = 0;
        int duplicate = 0;
        KinlineProperties.BirthdayReminder cfg = properties.getBirthdayReminder();
        for (Reminder r : plan) {
            for (Recipient to : r.recipients()) {
                if (dryRun) {
                    // 没配置微信时只记日志，便于本地核对提醒对象
                    log.info("[生日提醒·未配置微信，仅记录] 给 {} 发送：您的{}{}{}", to.name(), to.relation(), r.name(), when(r));
                    continue;
                }
                if (to.remaining() <= 0) {
                    noQuota++;
                    continue;
                }
                String key = SENT_KEY + date + ":" + r.personId() + ":" + to.memberId();
                if (!RedisUtils.setObjectIfAbsent(key, 1, Duration.ofDays(3))) {
                    duplicate++;
                    continue;
                }
                GenReminderSub sub = subMapper.selectOne(Wrappers.<GenReminderSub>lambdaQuery()
                    .eq(GenReminderSub::getMemberId, to.memberId()).eq(GenReminderSub::getTemplateId, templateId()));
                if (sub == null || sub.getRemaining() == null || sub.getRemaining() <= 0) {
                    noQuota++;
                    continue;
                }
                Map<String, String> data = new LinkedHashMap<>();
                data.put(cfg.getFieldName(), StrUtil.maxLength(r.name(), 18));
                data.put(cfg.getFieldDate(), r.solarDate());
                data.put(cfg.getFieldRemark(), StrUtil.maxLength("您的" + to.relation() + when(r) + "，农历" + r.lunarText(), 18));
                if (wechat.sendSubscribe(sub.getOpenid(), templateId(), "pages/person/detail?id=" + r.personId(), data)) {
                    subMapper.update(null, Wrappers.<GenReminderSub>lambdaUpdate()
                        .setSql("remaining = remaining - 1")
                        .eq(GenReminderSub::getSubId, sub.getSubId()).gt(GenReminderSub::getRemaining, 0));
                    sent++;
                } else {
                    // 发送失败允许下次重试
                    RedisUtils.deleteObject(key);
                }
            }
        }
        RunResult result = new RunResult(plan.size(), sent, noQuota, duplicate, dryRun);
        log.info("生日提醒 {}：{}", date, result);
        return result;
    }

    private static String when(Reminder r) {
        return r.daysBefore() == 0 ? "今天过生日" : r.daysBefore() == 1 ? "明天过生日" : r.daysBefore() + " 天后过生日";
    }

    // ---------------- 订阅 ----------------

    /** 族人在小程序里同意一次订阅，增加一次可提醒次数 */
    public int subscribe(GenMember member) {
        String tpl = templateId();
        if (StrUtil.isBlank(tpl)) {
            throw new ServiceException("服务器还没有配置生日提醒模板");
        }
        GenReminderSub sub = subMapper.selectOne(Wrappers.<GenReminderSub>lambdaQuery()
            .eq(GenReminderSub::getMemberId, member.getMemberId()).eq(GenReminderSub::getTemplateId, tpl));
        if (sub == null) {
            sub = new GenReminderSub();
            sub.setGenealogyId(member.getGenealogyId());
            sub.setMemberId(member.getMemberId());
            sub.setOpenid(member.getOpenid());
            sub.setTemplateId(tpl);
            sub.setRemaining(1);
            subMapper.insert(sub);
            return 1;
        }
        // 一次性订阅可以累积，但设个上限，避免误触攒太多
        int next = Math.min(30, (sub.getRemaining() == null ? 0 : sub.getRemaining()) + 1);
        subMapper.update(null, Wrappers.<GenReminderSub>lambdaUpdate()
            .set(GenReminderSub::getRemaining, next).set(GenReminderSub::getOpenid, member.getOpenid())
            .eq(GenReminderSub::getSubId, sub.getSubId()));
        return next;
    }

    public int remaining(GenMember member) {
        String tpl = templateId();
        if (StrUtil.isBlank(tpl)) {
            return 0;
        }
        GenReminderSub sub = subMapper.selectOne(Wrappers.<GenReminderSub>lambdaQuery()
            .eq(GenReminderSub::getMemberId, member.getMemberId()).eq(GenReminderSub::getTemplateId, tpl));
        return sub == null || sub.getRemaining() == null ? 0 : sub.getRemaining();
    }
}
