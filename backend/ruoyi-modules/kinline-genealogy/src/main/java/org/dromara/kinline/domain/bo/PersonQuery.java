package org.dromara.kinline.domain.bo;

import lombok.Data;

/**
 * 后台人物列表筛选条件
 */
@Data
public class PersonQuery {

    /** 姓名，模糊匹配 */
    private String name;

    /** 世代 */
    private Integer generation;

    /** 身份类型：clan 本宗 / spouse 嫁入配偶 / son_in_law 女婿 */
    private String memberType;

    /** 性别 M / F */
    private String gender;

    /** 生存状态：true 在世 / false 已故 */
    private Boolean alive;

    /** 微信认领：true 已绑定 / false 未认领 */
    private Boolean bound;

    /** 只看待核实 */
    private Boolean pendingVerify;
}
