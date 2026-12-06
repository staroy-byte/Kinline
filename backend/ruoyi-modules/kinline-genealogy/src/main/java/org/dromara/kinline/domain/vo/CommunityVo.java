package org.dromara.kinline.domain.vo;

import java.util.List;

/**
 * 小程序：家族通知与缅怀追思。
 */
public final class CommunityVo {

    private CommunityVo() {
    }

    /** 发言人：显示谱中姓名（没认领的显示微信昵称） */
    public record Author(Long memberId, Long personId, String name, Integer generation, boolean owner) {
    }

    public record NoticeItem(Long postId, String title, String excerpt, Author author, int likeCount,
                             int commentCount, boolean liked, String createTime) {
    }

    public record CommentItem(Long commentId, String content, Author author, String createTime, boolean mine) {
    }

    public record NoticeDetail(Long postId, String title, String content, Author author, int likeCount,
                               int commentCount, boolean liked, List<String> likerNames, String createTime,
                               List<CommentItem> comments, boolean canComment, boolean canManage) {
    }

    public record NoticeForm(String title, String content) {
    }

    public record CommentForm(String content) {
    }

    public record BlessingItem(Long blessingId, String type, String message, Author author, String createTime) {
    }

    public record Memorial(Long personId, String name, Integer generation, String rankLabel, String lifeText,
                           Integer ageAtDeath, long flowers, long lamps, long messages, long visitorsToday,
                           boolean flowerToday, boolean lampToday, boolean commentEnabled,
                           List<BlessingItem> recent) {
    }

    public record BlessingForm(String type, String message) {
    }

    // ---------- 后台 ----------

    public record AdminNotice(Long postId, String title, String content, String authorName, int likeCount,
                              int commentCount, String createTime) {
    }

    public record AdminBlessing(Long blessingId, Long personId, String personName, String type, String message,
                                String authorName, String createTime) {
    }
}
