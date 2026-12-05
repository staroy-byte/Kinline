package org.dromara.kinline.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

/**
 * 通知评论（gen_comment）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gen_comment")
public class GenComment extends BaseEntity {

    /**
     * 主键
     */
    @TableId(value = "comment_id")
    private Long commentId;

    /**
     * 家谱ID
     */
    private Long genealogyId;

    /**
     * 通知ID
     */
    private Long postId;

    /**
     * 评论人成员ID
     */
    private Long memberId;

    /**
     * 内容
     */
    private String content;

    /**
     * 内容安全状态
     */
    private String auditStatus;

    /**
     * 删除标志（0 存在 1 删除）
     */
    @TableLogic
    private String delFlag;
}
