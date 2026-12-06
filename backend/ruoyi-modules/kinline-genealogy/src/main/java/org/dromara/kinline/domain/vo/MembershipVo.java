package org.dromara.kinline.domain.vo;

import java.util.List;
import java.util.Map;

/**
 * 小程序：加入家谱（认领 / 申请建档）、资料修改申请、谱主审核。
 */
public final class MembershipVo {

    private MembershipVo() {
    }

    // ---------------- 加入家谱 ----------------

    /** 可认领的人物 */
    public record Candidate(Long personId, String name, Integer generation, String rankLabel, String fatherName) {
    }

    public record ClaimForm(Long personId, String nickname) {
    }

    /** 「谱中暂无我」：填姓名并选父母或配偶 */
    public record CreateForm(String nickname, String name, String gender, Long fatherId, Long motherId, Long spouseId,
                             Integer birthLunarYear, Integer birthLunarMonth, Integer birthLunarDay, String note) {
    }

    public record JoinStatus(String joinStatus, String applyType, String nickname, String applicantName,
                             String identityText, String submitTime, String ownerName, String genealogyName) {
    }

    // ---------------- 资料修改 ----------------

    /**
     * 一条修改：op=update 改锚点人物的字段；op=add 为锚点人物添加亲属（relation：spouse/son/daughter/father/mother）。
     * fields 为人物字段（与后台 PersonForm 同名），before 为提交时的原值（仅 update）。
     */
    public record ChangeItem(String op, String relation, Map<String, Object> fields, Map<String, Object> before) {
    }

    public record ChangePayload(List<ChangeItem> items) {
    }

    public record ChangeForm(Long anchorPersonId, List<ChangeItem> items) {
    }

    public record SubmitResult(Long requestId, boolean applied) {
    }

    /** 审核与「我提交的修改」里的一行摘要 */
    public record DiffLine(String label, String before, String after) {
    }

    public record ChangeSummary(Long requestId, Long anchorPersonId, String anchorText, String submitterName,
                                String title, List<DiffLine> lines, String note, String status,
                                String reviewComment, String createTime) {
    }

    // ---------------- 审核中心 ----------------

    public record JoinRequest(Long memberId, String nickname, String applyType, List<DiffLine> lines, String createTime) {
    }

    public record AuditOverview(long pending, long processedToday, List<JoinRequest> joins, List<ChangeSummary> changes) {
    }

    public record ReviewForm(boolean approve, String comment) {
    }

    // ---------------- 修订日志 ----------------

    public record AuditLogItem(Long logId, String time, String operator, String targetName, String action,
                               String actionText, List<DiffLine> lines, boolean canRollback, boolean rolledBack,
                               Long changeRequestId) {
    }
}
