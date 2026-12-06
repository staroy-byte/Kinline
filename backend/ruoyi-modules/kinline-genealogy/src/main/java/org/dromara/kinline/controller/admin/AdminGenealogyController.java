package org.dromara.kinline.controller.admin;

import cn.dev33.satoken.annotation.SaCheckPermission;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.web.core.BaseController;
import org.dromara.kinline.domain.GenGenealogy;
import org.dromara.kinline.domain.vo.DashboardVo;
import org.dromara.kinline.service.IGenealogyAdminService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理后台：家谱概览
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/kinline/admin/genealogy")
public class AdminGenealogyController extends BaseController {

    private final IGenealogyAdminService adminService;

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
     * 全局评论开关（小程序提审期可一键关闭）
     */
    @SaCheckPermission("kinline:genealogy:edit")
    @Log(title = "家谱评论开关", businessType = BusinessType.UPDATE)
    @PutMapping("/comment")
    public R<Void> setComment(@RequestParam boolean enabled) {
        adminService.setCommentEnabled(enabled);
        return R.ok();
    }
}
