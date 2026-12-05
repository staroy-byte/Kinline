package org.dromara.kinline.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

/**
 * 通知点赞（gen_post_like）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gen_post_like")
public class GenPostLike extends BaseEntity {

    /**
     * 主键
     */
    @TableId(value = "id")
    private Long id;

    /**
     * 家谱ID
     */
    private Long genealogyId;

    /**
     * 通知ID
     */
    private Long postId;

    /**
     * 点赞人成员ID
     */
    private Long memberId;
}
