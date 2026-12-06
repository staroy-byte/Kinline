package org.dromara.kinline.controller.admin;

import cn.dev33.satoken.annotation.SaCheckPermission;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.common.web.core.BaseController;
import org.dromara.kinline.domain.vo.CommunityVo;
import org.dromara.kinline.service.impl.CommunityServiceImpl;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 管理后台：通知与追思管理
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/kinline/admin/content")
public class AdminContentController extends BaseController {

    private final CommunityServiceImpl communityService;

    @SaCheckPermission("kinline:content:list")
    @GetMapping("/notices")
    public TableDataInfo<CommunityVo.AdminNotice> notices(PageQuery pageQuery) {
        return communityService.adminNotices(pageQuery);
    }

    @SaCheckPermission("kinline:content:edit")
    @Log(title = "家族通知", businessType = BusinessType.INSERT)
    @PostMapping("/notices")
    public R<Long> publish(@RequestBody CommunityVo.NoticeForm form) {
        return R.ok(communityService.adminPublish(form));
    }

    @SaCheckPermission("kinline:content:remove")
    @Log(title = "家族通知", businessType = BusinessType.DELETE)
    @DeleteMapping("/notices/{postId}")
    public R<Void> deleteNotice(@PathVariable Long postId) {
        communityService.adminDeleteNotice(postId);
        return R.ok();
    }

    @SaCheckPermission("kinline:content:list")
    @GetMapping("/notices/{postId}/comments")
    public R<List<CommunityVo.CommentItem>> comments(@PathVariable Long postId) {
        return R.ok(communityService.adminComments(postId));
    }

    @SaCheckPermission("kinline:content:remove")
    @Log(title = "通知评论", businessType = BusinessType.DELETE)
    @DeleteMapping("/comments/{commentId}")
    public R<Void> deleteComment(@PathVariable Long commentId) {
        communityService.adminDeleteComment(commentId);
        return R.ok();
    }

    @SaCheckPermission("kinline:content:list")
    @GetMapping("/blessings")
    public TableDataInfo<CommunityVo.AdminBlessing> blessings(PageQuery pageQuery, @RequestParam(required = false) String type) {
        return communityService.adminBlessings(pageQuery, type);
    }

    @SaCheckPermission("kinline:content:remove")
    @Log(title = "追思寄语", businessType = BusinessType.DELETE)
    @DeleteMapping("/blessings/{blessingId}")
    public R<Void> deleteBlessing(@PathVariable Long blessingId) {
        communityService.adminDeleteBlessing(blessingId);
        return R.ok();
    }
}
