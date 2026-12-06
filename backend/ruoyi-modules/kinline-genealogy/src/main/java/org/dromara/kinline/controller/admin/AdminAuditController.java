package org.dromara.kinline.controller.admin;

import cn.dev33.satoken.annotation.SaCheckPermission;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.common.web.core.BaseController;
import org.dromara.kinline.domain.vo.MembershipVo;
import org.dromara.kinline.service.impl.MembershipServiceImpl;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理后台：认领与修改审核、修订日志
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/kinline/admin")
public class AdminAuditController extends BaseController {

    private final MembershipServiceImpl membershipService;

    @SaCheckPermission("kinline:audit:list")
    @GetMapping("/audit")
    public R<MembershipVo.AuditOverview> overview() {
        return R.ok(membershipService.auditOverview());
    }

    @SaCheckPermission("kinline:audit:review")
    @Log(title = "加入审核", businessType = BusinessType.UPDATE)
    @PostMapping("/audit/join/{memberId}")
    public R<Void> reviewJoin(@PathVariable Long memberId, @RequestBody MembershipVo.ReviewForm form) {
        membershipService.reviewJoinByAdmin(LoginHelper.getUsername(), memberId, form);
        return R.ok();
    }

    @SaCheckPermission("kinline:audit:review")
    @Log(title = "修改审核", businessType = BusinessType.UPDATE)
    @PostMapping("/audit/change/{requestId}")
    public R<Void> reviewChange(@PathVariable Long requestId, @RequestBody MembershipVo.ReviewForm form) {
        membershipService.reviewChangeByAdmin(LoginHelper.getUsername(), requestId, form);
        return R.ok();
    }

    @SaCheckPermission("kinline:log:list")
    @GetMapping("/logs")
    public TableDataInfo<MembershipVo.AuditLogItem> logs(PageQuery pageQuery, @RequestParam(required = false) String action) {
        return membershipService.auditLogs(pageQuery, action);
    }

    @SaCheckPermission("kinline:log:rollback")
    @Log(title = "修订回滚", businessType = BusinessType.UPDATE)
    @PostMapping("/logs/{logId}/rollback")
    public R<Void> rollback(@PathVariable Long logId) {
        membershipService.rollback(LoginHelper.getUsername(), logId);
        return R.ok();
    }
}
