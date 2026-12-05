package org.dromara.kinline.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.util.Date;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

/**
 * 修改申请（微批次）（gen_change_request）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gen_change_request")
public class GenChangeRequest extends BaseEntity {

    /**
     * 主键
     */
    @TableId(value = "request_id")
    private Long requestId;

    /**
     * 家谱ID
     */
    private Long genealogyId;

    /**
     * 锚点人物ID
     */
    private Long anchorPersonId;

    /**
     * 微批次变更 JSON（可含新增配偶、多名子女及临时引用）
     */
    private String payload;

    /**
     * 提交人成员ID
     */
    private Long submitterMemberId;

    /**
     * 审核人成员ID
     */
    private Long reviewerMemberId;

    /**
     * 状态（pending / approved / rejected）
     */
    private String status;

    /**
     * 审核意见
     */
    private String reviewComment;

    /**
     * 审核时间
     */
    private Date reviewedTime;
}
