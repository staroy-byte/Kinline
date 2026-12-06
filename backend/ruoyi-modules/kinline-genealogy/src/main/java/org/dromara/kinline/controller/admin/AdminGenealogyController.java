package org.dromara.kinline.controller.admin;

import cn.dev33.satoken.annotation.SaCheckPermission;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.web.core.BaseController;
import org.dromara.kinline.domain.GenGenealogy;
import org.dromara.kinline.domain.bo.GenealogyForm;
import org.dromara.kinline.domain.vo.DashboardVo;
import org.dromara.kinline.service.IGenealogyAdminService;
import org.dromara.kinline.service.impl.BirthdayReminderServiceImpl;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

/**
 * 管理后台：家谱概览与基础信息、生日提醒
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/kinline/admin/genealogy")
public class AdminGenealogyController extends BaseController {

    private final IGenealogyAdminService adminService;
    private final BirthdayReminderServiceImpl reminderService;

    /**
     * 当前家谱（顶栏显示用）
     */
    @GetMapping("/current")
    public R<GenGenealogy> current() {
        return R.ok(adminService.currentGenealogy());
    }

    /**
     * 首页概览
     */
    @GetMapping("/dashboard")
    public R<DashboardVo> dashboard() {
        return R.ok(adminService.dashboard());
    }

    /**
     * 修改家谱基础信息
     */
    @SaCheckPermission("kinline:genealogy:edit")
    @Log(title = "家谱基础信息", businessType = BusinessType.UPDATE)
    @PutMapping("/info")
    public R<Void> updateInfo(@RequestBody GenealogyForm form) {
        adminService.updateGenealogy(form);
        return R.ok();
    }

    /**
     * 全局评论开关（小程序提审期可一键关闭）
     */
    @SaCheckPermission("kinline:genealogy:edit")
    @Log(title = "家谱评论开关", businessType = BusinessType.UPDATE)
    @PutMapping("/comment")
    public R<Void> setComment(@RequestParam boolean enabled) {
        adminService.setCommentEnabled(enabled);
        return R.ok();
    }

    /**
     * 生日提醒预览：某天会提醒谁、发给谁
     */
    @SaCheckPermission("kinline:genealogy:query")
    @GetMapping("/birthday-plan")
    public R<List<BirthdayReminderServiceImpl.Reminder>> birthdayPlan(
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return R.ok(reminderService.plan(date == null ? LocalDate.now() : date));
    }

    /**
     * 立即执行一次今天的生日提醒（同一天不会重复发送）
     */
    @SaCheckPermission("kinline:genealogy:edit")
    @Log(title = "生日提醒", businessType = BusinessType.OTHER)
    @PostMapping("/birthday-run")
    public R<BirthdayReminderServiceImpl.RunResult> birthdayRun() {
        return R.ok(reminderService.run(LocalDate.now()));
    }
}
