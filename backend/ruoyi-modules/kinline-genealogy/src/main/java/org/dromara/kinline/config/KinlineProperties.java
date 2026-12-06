package org.dromara.kinline.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

/**
 * 承脉业务配置（application.yml 中的 kinline.*）
 */
@Data
@ConfigurationProperties(prefix = "kinline")
public class KinlineProperties {

    private Wechat wechat = new Wechat();

    private BirthdayReminder birthdayReminder = new BirthdayReminder();

    /**
     * 开发登录：不经微信，直接以谱中某人的身份登录小程序。只用于本地测试，正式环境必须关闭。
     */
    private boolean devLogin = false;

    @Data
    public static class Wechat {
        /** 小程序 AppID */
        private String appId;
        /** 小程序 AppSecret */
        private String appSecret;
        /** 生日提醒订阅消息模板 ID */
        private String birthdayTemplateId;
    }

    @Data
    public static class BirthdayReminder {
        /** 定时任务表达式 */
        private String cron = "0 0 8 * * ?";
        /** 提前几天提醒，默认前 1 天和当天 */
        private List<Integer> daysBefore = List.of(1, 0);
        /**
         * 订阅消息模板里的字段名。按客户在微信公众平台选用的模板填写，
         * 例如「生日提醒」模板常见为 thing1 寿星、date2 生日日期、thing3 备注。
         */
        private String fieldName = "thing1";
        private String fieldDate = "date2";
        private String fieldRemark = "thing3";
    }
}
