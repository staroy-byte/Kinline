package org.dromara.kinline.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

/**
 * 订阅消息额度（gen_reminder_sub）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gen_reminder_sub")
public class GenReminderSub extends BaseEntity {

    /**
     * 主键
     */
    @TableId(value = "sub_id")
    private Long subId;

    /**
     * 家谱ID
     */
    private Long genealogyId;

    /**
     * 成员ID
     */
    private Long memberId;

    /**
     * 微信 openid
     */
    private String openid;

    /**
     * 订阅消息模板ID
     */
    private String templateId;

    /**
     * 剩余可推送次数
     */
    private Integer remaining;
}
