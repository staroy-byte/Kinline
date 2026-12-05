package org.dromara.kinline.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

/**
 * 人物媒体（gen_media）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gen_media")
public class GenMedia extends BaseEntity {

    /**
     * 主键
     */
    @TableId(value = "media_id")
    private Long mediaId;

    /**
     * 家谱ID
     */
    private Long genealogyId;

    /**
     * 人物ID
     */
    private Long personId;

    /**
     * 对象存储记录ID（sys_oss）
     */
    private Long ossId;

    /**
     * 本地存储相对路径（不用云存储时）
     */
    private String storagePath;

    /**
     * 审核状态（pending / approved / rejected）
     */
    private String auditStatus;

    /**
     * 删除标志（0 存在 1 删除）
     */
    @TableLogic
    private String delFlag;
}
