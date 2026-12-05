package org.dromara.kinline.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

/**
 * 追思（gen_blessing）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gen_blessing")
public class GenBlessing extends BaseEntity {

    /**
     * 主键
     */
    @TableId(value = "blessing_id")
    private Long blessingId;

    /**
     * 家谱ID
     */
    private Long genealogyId;

    /**
     * 追思对象（已故人物）ID
     */
    private Long personId;

    /**
     * 族人成员ID
     */
    private Long memberId;

    /**
     * 类型（flower 献花 / lamp 点亮心灯 / message 寄语）
     */
    private String blessingType;

    /**
     * 寄语内容
     */
    private String message;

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
