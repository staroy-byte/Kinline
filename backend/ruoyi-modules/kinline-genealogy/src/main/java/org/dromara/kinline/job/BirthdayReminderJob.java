package org.dromara.kinline.job;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.kinline.service.impl.BirthdayReminderServiceImpl;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

/**
 * 农历生日提醒定时任务（默认每天 08:00）。具体规则见 {@link BirthdayReminderServiceImpl}。
 * 同一天重复执行不会重复发送（Redis 去重）。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class BirthdayReminderJob {

    private final BirthdayReminderServiceImpl reminderService;

    @Scheduled(cron = "${kinline.birthday-reminder.cron:0 0 8 * * ?}")
    public void run() {
        try {
            reminderService.run(LocalDate.now());
        } catch (Exception e) {
            log.error("生日提醒任务执行失败", e);
        }
    }
}
