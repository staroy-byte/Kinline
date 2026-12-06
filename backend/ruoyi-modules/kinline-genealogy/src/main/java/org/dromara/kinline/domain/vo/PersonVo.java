package org.dromara.kinline.domain.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.util.Date;

/**
 * 后台人物列表 / 详情。除人物本身字段外，带上展示用的派生字段。
 */
@Data
public class PersonVo {

    private Long personId;
    private Long genealogyId;
    private String name;
    private String gender;
    private Integer generation;
    private Integer siblingOrder;
    private String memberType;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private Date birthSolar;
    private Integer birthLunarYear;
    private Integer birthLunarMonth;
    private Integer birthLunarDay;
    private Boolean birthLunarLeap;
    private String birthText;

    private Boolean alive;
    @JsonFormat(pattern = "yyyy-MM-dd")
    private Date deathSolar;
    private String deathText;

    private String maidenFatherName;
    private String maidenNativePlace;
    private String childrenNote;
    private String residence;
    private String biography;
    private Boolean birthdayHidden;
    private String sourceNote;
    private Boolean pendingVerify;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date updateTime;

    // ---------- 派生字段 ----------

    /** 排行称呼：长子、次女、配偶、始祖 */
    private String rankLabel;
    /** 生卒展示：在世「1947-12-28（冬月初八）」，已故「1908 — 1976」 */
    private String lifeText;
    /** 父母与配偶摘要：「父 李德福 · 配 陈氏」 */
    private String relationText;

    private Long fatherId;
    private Long motherId;
    private Long spouseId;

    /** 已绑定的微信成员昵称，未认领为空 */
    private String boundNickname;
    /** 是否谱主 */
    private Boolean owner;
}
