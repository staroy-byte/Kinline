package org.dromara.kinline.controller.app;

import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.kinline.app.AppStp;
import org.dromara.kinline.domain.vo.AppVo;
import org.dromara.kinline.service.impl.AppServiceImpl;
import org.dromara.kinline.service.impl.BirthdayReminderServiceImpl;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 小程序端：族人登录后的接口。鉴权见 AppAuthInterceptor。
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/kinline/app")
public class AppController {

    private final AppServiceImpl appService;
    private final BirthdayReminderServiceImpl reminderService;

    /**
     * 当前族人（未通过审核也能访问，用于判断跳转）
     */
    @GetMapping("/me")
    public R<AppVo.Me> me() {
        return R.ok(appService.me(AppStp.currentMember()));
    }

    /**
     * 隐藏 / 公开我的生日
     */
    @PutMapping("/me/birthday-hidden")
    public R<Void> setBirthdayHidden(@RequestParam boolean hidden) {
        appService.setBirthdayHidden(AppStp.currentMember(), hidden);
        return R.ok();
    }

    /**
     * 族人在小程序里同意一次生日提醒订阅，返回剩余可提醒次数
     */
    @PostMapping("/me/reminder-sub")
    public R<Integer> subscribeReminder() {
        return R.ok(reminderService.subscribe(AppStp.currentMember()));
    }

    /**
     * 首页：家谱信息、近期生日、家族通知
     */
    @GetMapping("/home")
    public R<AppVo.Home> home() {
        return R.ok(appService.home(AppStp.currentMember()));
    }

    /**
     * 整部族谱（约 500 人一次返回，小程序本地排布和计算称谓）
     */
    @GetMapping("/tree")
    public R<AppVo.Tree> tree() {
        return R.ok(appService.tree(AppStp.currentMember()));
    }

    /**
     * 人物详情
     */
    @GetMapping("/person/{personId}")
    public R<AppVo.PersonDetail> person(@PathVariable Long personId) {
        return R.ok(appService.personDetail(AppStp.currentMember(), personId));
    }
}
