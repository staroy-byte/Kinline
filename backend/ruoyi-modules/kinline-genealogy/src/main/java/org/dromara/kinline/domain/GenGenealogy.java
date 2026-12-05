package org.dromara.kinline.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

/**
 * 家谱（gen_genealogy）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gen_genealogy")
public class GenGenealogy extends BaseEntity {

    /**
     * 主键
     */
    @TableId(value = "genealogy_id")
    private Long genealogyId;

    /**
     * 姓氏
     */
    private String surname;

    /**
     * 谱名
     */
    private String name;

    /**
     * 堂号
     */
    private String hallName;

    /**
     * 祖籍
     */
    private String ancestralHome;

    /**
     * 始祖人物ID
     */
    private Long founderPersonId;

    /**
     * 谱序
     */
    private String preface;

    /**
     * 家训
     */
    private String familyMotto;

    /**
     * 是否允许评论（提审期可关闭）
     */
    private Boolean commentEnabled;

    /**
     * 删除标志（0 存在 1 删除）
     */
    @TableLogic
    private String delFlag;
}
