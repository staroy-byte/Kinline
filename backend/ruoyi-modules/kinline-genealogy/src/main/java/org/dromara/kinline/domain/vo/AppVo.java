package org.dromara.kinline.domain.vo;

import java.util.List;

/**
 * 小程序接口的返回结构。
 */
public final class AppVo {

    private AppVo() {
    }

    /** 登录结果 */
    public record LoginResult(String token, Long memberId, String joinStatus) {
    }

    /** 开发登录可选的人物 */
    public record DevPerson(Long personId, String name, Integer generation, String rankLabel, boolean alive) {
    }

    public record GenealogyBrief(Long genealogyId, String name, String hallName, String ancestralHome,
                                 int totalPersons, int generationCount, long aliveCount) {
    }

    /** 当前族人 */
    public record Me(Long memberId, String joinStatus, String role, boolean owner,
                     GenealogyBrief genealogy, PersonVo person, long pendingAudit,
                     String birthdayTemplateId, int reminderRemaining) {
    }

    public record UpcomingBirthday(Long personId, String name, int generation, String lunarText,
                                   String solarDate, long daysLeft, Integer age, String milestone) {
    }

    public record NoticeBrief(Long postId, String title, String excerpt, String authorName,
                              int likeCount, int commentCount, String createTime) {
    }

    /** 首页 */
    public record Home(GenealogyBrief genealogy, List<UpcomingBirthday> birthdays, List<NoticeBrief> notices) {
    }

    /** 族谱树节点：只带画树和算称谓需要的字段 */
    public record TreeNode(Long id, String name, String gender, Integer generation, Integer siblingOrder,
                           String memberType, boolean alive, String rankLabel,
                           Long fatherId, Long motherId, List<Long> spouseIds, boolean pendingVerify,
                           Integer birthYear) {
    }

    public record Tree(GenealogyBrief genealogy, Long founderId, Long meId, List<TreeNode> nodes) {
    }

    /** 人物详情里的亲属条目 */
    public record Relative(Long id, String name, String rankLabel, boolean alive, String lifeText) {
    }

    public record BlessingStats(long flowers, long lamps, long messages) {
    }

    /** 人物详情 */
    public record PersonDetail(PersonVo person, boolean isMe, boolean canEdit, boolean birthdayVisible,
                               String birthGanZhi, String deathGanZhi, Integer ageAtDeath,
                               List<Relative> parents, List<Relative> spouses, List<Relative> children,
                               BlessingStats blessings) {
    }
}
