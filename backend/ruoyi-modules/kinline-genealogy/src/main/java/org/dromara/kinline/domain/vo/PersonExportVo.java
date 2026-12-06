package org.dromara.kinline.domain.vo;

import cn.idev.excel.annotation.ExcelProperty;
import lombok.Data;

/**
 * 导出整谱名录
 */
@Data
public class PersonExportVo {

    @ExcelProperty("姓名")
    private String name;

    @ExcelProperty("性别")
    private String gender;

    @ExcelProperty("世代")
    private Integer generation;

    @ExcelProperty("排行")
    private String rankLabel;

    @ExcelProperty("身份")
    private String memberType;

    @ExcelProperty("生卒")
    private String lifeText;

    @ExcelProperty("父母 / 配偶")
    private String relationText;

    @ExcelProperty("状态")
    private String status;

    @ExcelProperty("娘家父亲")
    private String maidenFatherName;

    @ExcelProperty("娘家籍贯")
    private String maidenNativePlace;

    @ExcelProperty("子女简述")
    private String childrenNote;

    @ExcelProperty("居住地")
    private String residence;

    @ExcelProperty("资料来源")
    private String sourceNote;

    @ExcelProperty("微信认领")
    private String boundNickname;
}
