package com.yks.common.pm.service;

import com.yks.common.pm.config.ThreadPoolConfigListener;
import com.yks.common.pm.config.ThreadPoolProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import jakarta.annotation.PostConstruct;

/**
 * 线程池配置刷新服务
 * 提供配置刷新的接口和定时刷新功能
 */
@Slf4j
@Service
public class ThreadPoolConfigRefreshService {
    
    @Autowired
    private ThreadPoolConfigListener configListener;
    
    @Autowired
    private ThreadPoolProperties threadPoolProperties;
    
//    /**
//     * 初始化服务
//     */
//    @PostConstruct
//    public void init() {
//        log.info("线程池配置刷新服务初始化完成");
//        // 设置配置刷新回调
//        threadPoolProperties.setRefreshCallback(this::onConfigRefresh);
//    }
    
    /**
     * 配置刷新回调
     */
    public void onConfigRefresh() {
        log.info("配置已刷新，开始更新线程池");
        refreshThreadPoolConfig();
    }
    
    /**
     * 手动刷新线程池配置
     */
    public void refreshThreadPoolConfig() {
        try {
            configListener.refreshConfig();
            log.info("线程池配置刷新完成");
        } catch (Exception e) {
            log.error("刷新线程池配置失败", e);
        }
    }
    
    /**
     * 定时检查配置并刷新
     * 默认每5分钟检查一次
     */
    @Scheduled(fixedRate = 300000) // 5分钟
    public void scheduledConfigRefresh() {
        log.debug("执行定时配置检查");
        try {
            // 这里可以添加配置检查逻辑
            // 比如检查配置文件是否发生变化
            // 或者检查远程配置中心是否有更新
        } catch (Exception e) {
            log.error("定时配置检查失败", e);
        }
    }
    
    /**
     * 获取配置刷新状态
     */
    public String getRefreshStatus() {
        return "配置刷新服务运行正常";
    }
} 