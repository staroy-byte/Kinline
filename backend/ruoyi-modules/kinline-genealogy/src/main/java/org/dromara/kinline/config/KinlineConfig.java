package org.dromara.kinline.config;

import lombok.RequiredArgsConstructor;
import org.dromara.kinline.app.AppAuthInterceptor;
import org.dromara.kinline.mapper.GenMemberMapper;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * 承脉模块配置：
 * <ul>
 *     <li>启用业务配置项和 Spring 定时任务（生日提醒；本项目不部署 SnailJob）；</li>
 *     <li>小程序接口 /kinline/app/** 使用独立的族人登录体系（后台的拦截器已在 security.excludes 中排除这些路径）。</li>
 * </ul>
 */
@Configuration
@EnableScheduling
@RequiredArgsConstructor
@EnableConfigurationProperties(KinlineProperties.class)
public class KinlineConfig implements WebMvcConfigurer {

    private final GenMemberMapper memberMapper;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new AppAuthInterceptor(memberMapper))
            .addPathPatterns("/kinline/app/**")
            .excludePathPatterns("/kinline/app/auth/**");
    }
}
