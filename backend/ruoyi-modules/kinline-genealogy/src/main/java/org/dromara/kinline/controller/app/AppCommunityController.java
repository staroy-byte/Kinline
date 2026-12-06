package org.dromara.kinline.controller.app;

import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.idempotent.annotation.RepeatSubmit;
import org.dromara.kinline.app.AppStp;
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
 * 小程序端：家族通知、缅怀追思
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/kinline/app")
public class AppCommunityController {

    private final CommunityServiceImpl communityService;

    @GetMapping("/notices")
    public R<List<CommunityVo.NoticeItem>> notices(@RequestParam(defaultValue = "1") int pageNum,
                                                   @RequestParam(defaultValue = "10") int pageSize) {
        return R.ok(communityService.notices(AppStp.currentMember(), pageNum, Math.min(pageSize, 30)));
    }

    @GetMapping("/notices/{postId}")
    public R<CommunityVo.NoticeDetail> notice(@PathVariable Long postId) {
        return R.ok(communityService.notice(AppStp.currentMember(), postId));
    }

    /** 发布通知（谱主） */
    @RepeatSubmit
    @PostMapping("/notices")
    public R<Long> publish(@RequestBody CommunityVo.NoticeForm form) {
        return R.ok(communityService.publish(AppStp.currentMember(), form));
    }

    @DeleteMapping("/notices/{postId}")
    public R<Void> deleteNotice(@PathVariable Long postId) {
        communityService.deleteNotice(AppStp.currentMember(), postId);
        return R.ok();
    }

    /** 点赞 / 取消点赞，返回最新点赞数 */
    @PostMapping("/notices/{postId}/like")
    public R<Integer> like(@PathVariable Long postId) {
        return R.ok(communityService.toggleLike(AppStp.currentMember(), postId));
    }

    @RepeatSubmit(interval = 1000)
    @PostMapping("/notices/{postId}/comments")
    public R<Void> comment(@PathVariable Long postId, @RequestBody CommunityVo.CommentForm form) {
        communityService.comment(AppStp.currentMember(), postId, form);
        return R.ok();
    }

    @DeleteMapping("/comments/{commentId}")
    public R<Void> deleteComment(@PathVariable Long commentId) {
        communityService.deleteComment(AppStp.currentMember(), commentId);
        return R.ok();
    }

    @GetMapping("/memorial/{personId}")
    public R<CommunityVo.Memorial> memorial(@PathVariable Long personId,
                                            @RequestParam(defaultValue = "20") int limit) {
        return R.ok(communityService.memorial(AppStp.currentMember(), personId, limit));
    }

    /** 献花 / 点灯 / 寄语 */
    @RepeatSubmit(interval = 1000)
    @PostMapping("/memorial/{personId}")
    public R<Void> bless(@PathVariable Long personId, @RequestBody CommunityVo.BlessingForm form) {
        communityService.bless(AppStp.currentMember(), personId, form);
        return R.ok();
    }

    @DeleteMapping("/blessings/{blessingId}")
    public R<Void> deleteBlessing(@PathVariable Long blessingId) {
        communityService.deleteBlessing(AppStp.currentMember(), blessingId);
        return R.ok();
    }
}
