package com.yks.common.pm.config;

import com.yks.common.pm.manager.ThreadPoolManager;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 线程池自动配置类
 * 当引入此依赖时，会自动配置ThreadPoolManager
 */
@Configuration
@EnableConfigurationProperties(ThreadPoolProperties.class)
public class ThreadPoolAutoConfiguration {
    
    /**
     * 自动配置线程池管理器
     */
    @Bean
    @ConditionalOnMissingBean
    public ThreadPoolManager threadPoolManager(ThreadPoolProperties properties) {
        return new ThreadPoolManager(properties);
    }
} 