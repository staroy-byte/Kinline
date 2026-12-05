package org.dromara.kinline.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

/**
 * 修订记录（gen_audit_log）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gen_audit_log")
public class GenAuditLog extends BaseEntity {

    /**
     * 主键
     */
    @TableId(value = "log_id")
    private Long logId;

    /**
     * 家谱ID
     */
    private Long genealogyId;

    /**
     * 操作人成员ID
     */
    private Long operatorMemberId;

    /**
     * 目标表
     */
    private String targetTable;

    /**
     * 目标记录ID
     */
    private Long targetId;

    /**
     * 操作（insert / update / delete）
     */
    private String action;

    /**
     * 修改前快照 JSON
     */
    private String beforeSnapshot;

    /**
     * 修改后快照 JSON
     */
    private String afterSnapshot;

    /**
     * 来源修改申请ID
     */
    private Long changeRequestId;
}
