package org.dromara.kinline.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import java.util.Date;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

/**
 * 人物（gen_person）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gen_person")
public class GenPerson extends BaseEntity {

    /**
     * 主键
     */
    @TableId(value = "person_id")
    private Long personId;

    /**
     * 家谱ID
     */
    private Long genealogyId;

    /**
     * 姓名
     */
    private String name;

    /**
     * 性别（1男 2女）
     */
    private String gender;

    /**
     * 世代号，按父亲自动 +1
     */
    private Integer generation;

    /**
     * 同辈排行：同父母子女不分男女统一排序
     */
    private Integer siblingOrder;

    /**
     * 出生公历日期
     */
    private Date birthSolar;

    /**
     * 出生农历年
     */
    private Integer birthLunarYear;

    /**
     * 出生农历月
     */
    private Integer birthLunarMonth;

    /**
     * 出生农历日
     */
    private Integer birthLunarDay;

    /**
     * 是否闰月出生
     */
    private Boolean birthLunarLeap;

    /**
     * 出生日期精度（exact 精确 / year 只知年份 / approx 约 / unknown 不详）
     */
    private String birthPrecision;

    /**
     * 出生日期展示文字，如「约 1940 年」
     */
    private String birthText;

    /**
     * 去世公历日期
     */
    private Date deathSolar;

    /**
     * 去世日期精度
     */
    private String deathPrecision;

    /**
     * 去世日期展示文字
     */
    private String deathText;

    /**
     * 是否在世
     */
    private Boolean alive;

    /**
     * 本宗/配偶标记（clan 本宗 / spouse 嫁入配偶 / son_in_law 女婿）
     */
    private String memberType;

    /**
     * 娘家：父亲姓名（嫁入配偶）
     */
    private String maidenFatherName;

    /**
     * 娘家：籍贯（嫁入配偶）
     */
    private String maidenNativePlace;

    /**
     * 子女简述（仅女儿可填，纯文本，不进族谱树）
     */
    private String childrenNote;

    /**
     * 居住地
     */
    private String residence;

    /**
     * 生平
     */
    private String biography;

    /**
     * 头像媒体ID
     */
    private Long avatarMediaId;

    /**
     * 本人隐藏生日：不展示、不推送生日提醒
     */
    private Boolean birthdayHidden;

    /**
     * 信息来源，如「三叔公口述」
     */
    private String sourceNote;

    /**
     * 待核实
     */
    private Boolean pendingVerify;

    /**
     * 删除标志（0 存在 1 删除）
     */
    @TableLogic
    private String delFlag;
}
