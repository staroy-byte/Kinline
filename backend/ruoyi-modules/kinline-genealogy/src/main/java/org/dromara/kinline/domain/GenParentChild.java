package org.dromara.kinline.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

/**
 * 亲子关系（gen_parent_child）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gen_parent_child")
public class GenParentChild extends BaseEntity {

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
     * 父/母人物ID
     */
    private Long parentId;

    /**
     * 子女人物ID
     */
    private Long childId;

    /**
     * 所属婚姻ID
     */
    private Long unionId;

    /**
     * 类型（birth 亲生 / adopted 过继 / foster 收养）
     */
    private String relationType;

    /**
     * 删除标志（0 存在 1 删除）
     */
    @TableLogic
    private String delFlag;
}
