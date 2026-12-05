package org.dromara.kinline.job;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.kinline.config.KinlineProperties;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 农历生日提醒。
 * <p>
 * 待实现的流程：
 * <ol>
 *     <li>查出所有在世、有农历生日、未隐藏生日的人物；</li>
 *     <li>用 {@link org.dromara.kinline.util.LunarBirthdayUtils} 算出今年生日的公历日期，
 *         按 days-before（默认前 1 天和当天）筛出今天要提醒的人；</li>
 *     <li>收件人为寿星的父母、祖父母、子女、孙辈中已加入家谱的成员；</li>
 *     <li>扣减 gen_reminder_sub 的订阅额度后发送微信订阅消息，额度为 0 的跳过（首页「近期生日」兜底）。</li>
 * </ol>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class BirthdayReminderJob {

    private final KinlineProperties properties;

    @Scheduled(cron = "${kinline.birthday-reminder.cron:0 0 8 * * ?}")
    public void run() {
        // TODO 实现生日提醒推送
        log.info("生日提醒任务触发，提前天数 {}（尚未实现推送）", properties.getBirthdayReminder().getDaysBefore());
    }
}
