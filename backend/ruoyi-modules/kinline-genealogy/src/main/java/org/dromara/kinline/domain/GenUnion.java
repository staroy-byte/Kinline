package org.dromara.kinline.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

/**
 * 婚姻（gen_union）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gen_union")
public class GenUnion extends BaseEntity {

    /**
     * 主键
     */
    @TableId(value = "union_id")
    private Long unionId;

    /**
     * 家谱ID
     */
    private Long genealogyId;

    /**
     * 一方（本宗）人物ID
     */
    private Long personAId;

    /**
     * 另一方人物ID
     */
    private Long personBId;

    /**
     * 类型（primary 元配 / successor 继配）
     */
    private String unionType;

    /**
     * 顺序
     */
    private Integer seq;

    /**
     * 删除标志（0 存在 1 删除）
     */
    @TableLogic
    private String delFlag;
}
