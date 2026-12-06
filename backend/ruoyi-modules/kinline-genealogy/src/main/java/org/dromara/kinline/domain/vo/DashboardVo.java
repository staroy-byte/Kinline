package org.dromara.kinline.domain.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 后台首页概览
 */
@Data
public class DashboardVo {

    private GenealogyInfo genealogy;

    /** 收录总人数、世代数、在世 / 已故 */
    private long totalPersons;
    private int generationCount;
    private long aliveCount;
    private long deceasedCount;

    /** 已绑定微信的族人数，以及占在世人数的比例（%） */
    private long boundMembers;
    private double boundRatio;

    /** 待处理审核：加入申请 + 资料修改 */
    private long pendingJoin;
    private long pendingChange;

    /** 未来 7 天（含今天）农历生日的在世人物 */
    private List<UpcomingBirthday> upcomingBirthdays = new ArrayList<>();

    /** 各世代人数 */
    private List<GenerationCount> generations = new ArrayList<>();

    /** 身份构成 */
    private long bloodMale;
    private long daughters;
    private long spouses;
    private long pendingVerify;

    /** 最近的认领与修改申请 */
    private List<RecentRequest> recentRequests = new ArrayList<>();

    /** 系统与定时任务状态 */
    private String birthdayCron;
    private boolean wechatConfigured;
    private boolean birthdayTemplateConfigured;

    @Data
    public static class GenealogyInfo {
        private Long genealogyId;
        private String name;
        private String hallName;
        private String ancestralHome;
        private String founderName;
        private String ownerName;
        private Integer ownerGeneration;
        private Boolean commentEnabled;
    }

    @Data
    public static class GenerationCount {
        private int generation;
        private long total;
        private long alive;
    }

    @Data
    public static class UpcomingBirthday {
        private Long personId;
        private String name;
        private int generation;
        private String lunarText;
        @JsonFormat(pattern = "yyyy-MM-dd")
        private Date solarDate;
        private long daysLeft;
    }

    @Data
    public static class RecentRequest {
        private Long requestId;
        private String submitter;
        private String summary;
        private String status;
        @JsonFormat(pattern = "yyyy-MM-dd HH:mm")
        private Date createTime;
    }
}
