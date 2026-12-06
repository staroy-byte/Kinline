package org.dromara.kinline.domain.bo;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.Date;

/**
 * 后台新增 / 修改人物
 */
@Data
public class PersonForm {

    /** 修改时必填 */
    private Long personId;

    @NotBlank(message = "姓名不能为空")
    @Size(max = 32, message = "姓名不能超过 32 个字")
    private String name;

    @NotBlank(message = "请选择性别")
    @Pattern(regexp = "M|F", message = "性别只能是 M 或 F")
    private String gender;

    @NotNull(message = "请填写世代")
    @Min(value = 1, message = "世代从 1 开始")
    @Max(value = 30, message = "世代不能超过 30")
    private Integer generation;

    /** 同一父亲名下子女的统一排行，不分男女 */
    private Integer siblingOrder;

    @NotBlank(message = "请选择身份类型")
    @Pattern(regexp = "clan|spouse|son_in_law", message = "身份类型只能是本宗、嫁入配偶或女婿")
    private String memberType;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private Date birthSolar;
    private Integer birthLunarYear;
    @Min(1) @Max(12)
    private Integer birthLunarMonth;
    @Min(1) @Max(30)
    private Integer birthLunarDay;
    private Boolean birthLunarLeap;
    /** 生辰不确定时的文字说明，如「约 1885 年」 */
    private String birthText;

    private Boolean alive;
    @JsonFormat(pattern = "yyyy-MM-dd")
    private Date deathSolar;
    private String deathText;

    private String maidenFatherName;
    private String maidenNativePlace;
    /** 女儿的子女简述（不入谱） */
    private String childrenNote;
    private String residence;
    private String biography;
    private Boolean birthdayHidden;
    /** 资料来源，如「老谱整理」「三叔公口述」 */
    private String sourceNote;
    private Boolean pendingVerify;

    /** 父亲（本宗）；留空表示不改动 / 无 */
    private Long fatherId;
    /** 母亲；留空表示不改动 / 无 */
    private Long motherId;
    /** 配偶；留空表示不改动 / 无 */
    private Long spouseId;
}
