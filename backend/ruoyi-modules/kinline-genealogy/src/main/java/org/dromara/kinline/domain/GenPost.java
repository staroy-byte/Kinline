package org.dromara.kinline.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

/**
 * 家族通知（gen_post）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gen_post")
public class GenPost extends BaseEntity {

    /**
     * 主键
     */
    @TableId(value = "post_id")
    private Long postId;

    /**
     * 家谱ID
     */
    private Long genealogyId;

    /**
     * 发布人成员ID（谱主）
     */
    private Long authorMemberId;

    /**
     * 标题
     */
    private String title;

    /**
     * 正文
     */
    private String content;

    /**
     * 图片 ossId 列表 JSON
     */
    private String images;

    /**
     * 内容安全状态
     */
    private String auditStatus;

    /**
     * 点赞数
     */
    private Integer likeCount;

    /**
     * 评论数
     */
    private Integer commentCount;

    /**
     * 删除标志（0 存在 1 删除）
     */
    @TableLogic
    private String delFlag;
}
