package org.dromara.kinline.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 承脉模块配置：启用业务配置项和 Spring 定时任务（生日提醒）。
 * 本项目不部署 SnailJob 服务，定时任务直接用 @Scheduled。
 */
@Configuration
@EnableScheduling
@EnableConfigurationProperties(KinlineProperties.class)
public class KinlineConfig {
}
