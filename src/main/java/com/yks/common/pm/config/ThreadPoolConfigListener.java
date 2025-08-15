package com.yks.common.pm.config;

import com.yks.common.pm.bean.ThreadPoolConfig;
import com.yks.common.pm.manager.ThreadPoolManager;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cloud.context.scope.refresh.RefreshScopeRefreshedEvent;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.event.EventListener;


/**
 * 线程池配置监听器
 * 用于监听配置变化并实时更新线程池
 * 当配置发生变化时，会自动更新线程池参数
 */
@Slf4j
@Configuration
public class ThreadPoolConfigListener {
    
    @Autowired(required = false)
    private ThreadPoolManager threadPoolManager;
    
    @Autowired
    private ThreadPoolProperties threadPoolProperties;

    /**
     * 应用上下文刷新事件监听
     * 当配置发生变化时，会触发此事件
     */
    @EventListener
    public void onRefreshScopeRefreshed(RefreshScopeRefreshedEvent event) {
        log.info("检测到应用上下文更新，开始更新线程池配置");
        updateThreadPoolsFromConfig();
    }
    
    /**
     * 手动触发配置刷新
     * 可以在需要时手动调用此方法
     */
    public void refreshConfig() {
        log.info("手动触发配置刷新");
        updateThreadPoolsFromConfig();
    }
    
    /**
     * 从配置更新线程池
     */
    public void updateThreadPoolsFromConfig() {
        if (threadPoolManager == null) {
            log.warn("ThreadPoolManager未初始化，跳过配置更新");
            return;
        }
        try {
            log.info("开始根据新配置更新线程池...");
            // 更新自定义线程池
            if (threadPoolProperties.getPools() != null) {
                threadPoolProperties.getPools().forEach(this::updateThreadPoolFromConfig);
            }
            log.info("线程池配置更新完成");
        } catch (Exception e) {
            log.error("更新线程池配置时发生错误", e);
        }
    }
    
    /**
     * 根据配置更新指定线程池
     */
    private void updateThreadPoolFromConfig(String poolName, ThreadPoolConfig config) {
        if (config == null || !config.isValid()) {
            log.warn("线程池 {} 的配置无效，跳过更新", poolName);
            return;
        }
        try {
            // 检查线程池是否存在
            if (!threadPoolManager.getAllPoolNames().contains(poolName)) {
                log.info("线程池 {} 不存在，将创建新的线程池", poolName);
                threadPoolManager.createThreadPool(poolName, config);
            } else {
                log.info("更新线程池 {} 的配置: {}", poolName, config.getConfigSummary());
                // 更新现有线程池的配置
                threadPoolManager.updateThreadPool(
                    poolName,
                    config.getCorePoolSize(),
                    config.getMaximumPoolSize(),
                    config.getQueueCapacity()
                );
            }
        } catch (Exception e) {
            log.error("更新线程池 {} 配置失败", poolName, e);
        }
    }
} 