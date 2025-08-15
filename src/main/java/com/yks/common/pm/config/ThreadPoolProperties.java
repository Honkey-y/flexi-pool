package com.yks.common.pm.config;

import com.yks.common.pm.bean.ThreadPoolConfig;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.cloud.context.config.annotation.RefreshScope;

import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * 线程池配置属性类
 * 支持通过yml文件配置多个线程池的参数
 * 支持配置刷新回调
 */
@Data
@Slf4j
@RefreshScope
@ConfigurationProperties(prefix = "thread-pool")
public class ThreadPoolProperties {
    
    /**
     * 默认线程池配置
     */
    private ThreadPoolConfig defaultConfig = new ThreadPoolConfig();
    
    /**
     * 自定义线程池配置，key为线程池名称
     */
    private Map<String, ThreadPoolConfig> pools;

} 