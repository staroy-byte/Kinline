package org.dromara.kinline.controller.app;

import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.idempotent.annotation.RepeatSubmit;
import org.dromara.kinline.app.AppStp;
import org.dromara.kinline.domain.vo.MembershipVo;
import org.dromara.kinline.service.impl.MembershipServiceImpl;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 小程序端：加入家谱、资料修改申请、谱主审核。
 * /me/** 下的接口未通过审核也能访问（用于申请加入）。
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/kinline/app")
public class AppMembershipController {

    private final MembershipServiceImpl membershipService;

    // ---------- 加入家谱 ----------

    @GetMapping("/me/join/candidates")
    public R<List<MembershipVo.Candidate>> candidates(@RequestParam String keyword,
                                                      @RequestParam(defaultValue = "false") boolean byFather) {
        return R.ok(membershipService.candidates(AppStp.currentMember(), keyword, byFather));
    }

    @RepeatSubmit
    @PostMapping("/me/join/claim")
    public R<Void> claim(@RequestBody MembershipVo.ClaimForm form) {
        membershipService.claim(AppStp.currentMember(), form);
        return R.ok();
    }

    @RepeatSubmit
    @PostMapping("/me/join/create")
    public R<Void> applyCreate(@RequestBody MembershipVo.CreateForm form) {
        membershipService.applyCreate(AppStp.currentMember(), form);
        return R.ok();
    }

    @GetMapping("/me/join")
    public R<MembershipVo.JoinStatus> joinStatus() {
        return R.ok(membershipService.joinStatus(AppStp.currentMember()));
    }

    // ---------- 资料修改 ----------

    /** 提交修改 / 新增亲属（谱主提交的直接生效） */
    @RepeatSubmit
    @PostMapping("/changes")
    public R<MembershipVo.SubmitResult> submitChange(@RequestBody MembershipVo.ChangeForm form) {
        return R.ok(membershipService.submitChange(AppStp.currentMember(), form));
    }

    @GetMapping("/changes/mine")
    public R<List<MembershipVo.ChangeSummary>> myChanges() {
        return R.ok(membershipService.myChanges(AppStp.currentMember()));
    }

    // ---------- 审核中心（谱主） ----------

    @GetMapping("/audit")
    public R<MembershipVo.AuditOverview> audit() {
        return R.ok(membershipService.auditOverview(AppStp.currentMember()));
    }

    @RepeatSubmit
    @PostMapping("/audit/join/{memberId}")
    public R<Void> reviewJoin(@PathVariable Long memberId, @RequestBody MembershipVo.ReviewForm form) {
        membershipService.reviewJoin(AppStp.currentMember(), memberId, form);
        return R.ok();
    }

    @RepeatSubmit
    @PostMapping("/audit/change/{requestId}")
    public R<Void> reviewChange(@PathVariable Long requestId, @RequestBody MembershipVo.ReviewForm form) {
        membershipService.reviewChange(AppStp.currentMember(), requestId, form);
        return R.ok();
    }
}
