package com.yks.common.pm.controller;

import com.yks.common.pm.manager.ThreadPoolManager;
import com.yks.common.pm.service.ThreadPoolConfigRefreshService;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ArrayBlockingQueue;

/**
 * 线程池管理控制器
 * 提供动态配置线程池的REST API
 */
@Slf4j
@RestController
@RequestMapping("/api/thread-pool")
public class ThreadPoolController {
    
    @Autowired
    private ThreadPoolManager threadPoolManager;
    
    @Autowired
    private ThreadPoolConfigRefreshService configRefreshService;
    
    /**
     * 获取所有线程池名称
     */
    @GetMapping("/names")
    public ResponseEntity<Set<String>> getAllPoolNames() {
        Set<String> names = threadPoolManager.getAllPoolNames();
        return ResponseEntity.ok(names);
    }
    
    /**
     * 获取所有线程池状态
     */
    @GetMapping("/status")
    public ResponseEntity<Map<String, ThreadPoolManager.ThreadPoolStatus>> getAllThreadPoolStatus() {
        Map<String, ThreadPoolManager.ThreadPoolStatus> status = threadPoolManager.getAllThreadPoolStatus();
        return ResponseEntity.ok(status);
    }
    
    /**
     * 获取指定线程池状态
     */
    @GetMapping("/status/{poolName}")
    public ResponseEntity<ThreadPoolManager.ThreadPoolStatus> getThreadPoolStatus(@PathVariable String poolName) {
        try {
            ThreadPoolManager.ThreadPoolStatus status = new ThreadPoolManager.ThreadPoolStatus(
                threadPoolManager.getThreadPool(poolName)
            );
            return ResponseEntity.ok(status);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().build();
        }
    }
    
    /**
     * 更新线程池配置
     */
    @PutMapping("/{poolName}/config")
    public ResponseEntity<String> updateThreadPoolConfig(
            @PathVariable String poolName,
            @RequestBody UpdateConfigRequest request) {
        try {
            threadPoolManager.updateThreadPool(
                poolName, 
                request.getCorePoolSize(), 
                request.getMaximumPoolSize(), 
                request.getQueueCapacity()
            );
            return ResponseEntity.ok("线程池配置更新成功");
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body("线程池不存在: " + poolName);
        } catch (Exception e) {
            log.error("更新线程池配置失败", e);
            return ResponseEntity.internalServerError().body("更新失败: " + e.getMessage());
        }
    }
    
    /**
     * 关闭线程池
     */
    @DeleteMapping("/{poolName}")
    public ResponseEntity<String> shutdownThreadPool(@PathVariable String poolName) {
        try {
            threadPoolManager.shutdownThreadPool(poolName);
            return ResponseEntity.ok("线程池已关闭");
        } catch (Exception e) {
            log.error("关闭线程池失败", e);
            return ResponseEntity.internalServerError().body("关闭失败: " + e.getMessage());
        }
    }
    
    /**
     * 手动刷新配置
     */
    @PostMapping("/refresh-config")
    public ResponseEntity<String> refreshConfig() {
        try {
            configRefreshService.refreshThreadPoolConfig();
            return ResponseEntity.ok("配置刷新成功");
        } catch (Exception e) {
            log.error("配置刷新失败", e);
            return ResponseEntity.internalServerError().body("配置刷新失败: " + e.getMessage());
        }
    }
    
    /**
     * 获取配置刷新状态
     */
    @GetMapping("/refresh-status")
    public ResponseEntity<String> getRefreshStatus() {
        String status = configRefreshService.getRefreshStatus();
        return ResponseEntity.ok(status);
    }
    
    /**
     * 健康检查
     */
    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> health() {
        Map<String, Object> health = Map.of(
            "status", "UP",
            "timestamp", System.currentTimeMillis(),
            "poolCount", threadPoolManager.getAllPoolNames().size(),
            "configRefreshEnabled", true
        );
        return ResponseEntity.ok(health);
    }
    
    /**
     * 更新配置请求
     */
    @Data
    public static class UpdateConfigRequest {
        private int corePoolSize;
        private int maximumPoolSize;
        private int queueCapacity;
    }
} 