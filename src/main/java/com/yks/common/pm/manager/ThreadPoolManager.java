package com.yks.common.pm.manager;

import com.google.common.util.concurrent.ThreadFactoryBuilder;
import com.yks.common.pm.ResizableCapacityLinkedBlockIngQueue;
import com.yks.common.pm.bean.ThreadPoolConfig;
import com.yks.common.pm.config.ThreadPoolProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.HashSet;
import java.util.Map;
import java.util.HashMap;
import java.util.Set;
import lombok.Data;

/**
 * 线程池管理器
 * 支持多个线程池的创建、管理和动态配置
 */
@Slf4j
@Component
public class ThreadPoolManager {

    private final ThreadPoolProperties properties;

    public ThreadPoolManager(ThreadPoolProperties properties) {
        this.properties = properties;
    }

    /**
     * 线程池映射表
     */
    private final ConcurrentHashMap<String, ThreadPoolExecutor> poolMap = new ConcurrentHashMap<>();
    
    /**
     * 监控线程池状态的任务调度器
     */
    private final ScheduledExecutorService monitorScheduler = Executors.newSingleThreadScheduledExecutor(
        new ThreadFactoryBuilder().setNameFormat("thread-pool-monitor-%d").build()
    );
    
    /**
     * 初始化线程池
     */
    @PostConstruct
    public void init() {
        log.info("开始初始化线程池管理器...");
        
        // 创建默认线程池
        createThreadPool("default", properties.getDefaultConfig());
        
        // 创建自定义线程池
        if (properties.getPools() != null) {
            properties.getPools().forEach(this::createThreadPool);
        }
        
        // 启动监控任务
        startMonitorTask();
        
        log.info("线程池管理器初始化完成，共创建 {} 个线程池", poolMap.size());
    }
    
    /**
     * 创建线程池
     */
    public ThreadPoolExecutor createThreadPool(String poolName, ThreadPoolConfig config) {
        if (poolMap.containsKey(poolName)) {
            log.warn("线程池 {} 已存在，将重新创建", poolName);
        }
        
        // 创建可调整容量的队列
        ResizableCapacityLinkedBlockIngQueue<Runnable> workQueue = 
            new ResizableCapacityLinkedBlockIngQueue<>(config.getQueueCapacity());
        
        // 创建线程工厂
        ThreadFactory threadFactory = new ThreadFactoryBuilder()
            .setNameFormat(config.getThreadNamePrefix() + "-%d")
            .build();
        
        // 创建拒绝策略
        RejectedExecutionHandler rejectedHandler = createRejectedExecutionHandler(config.getRejectedExecutionHandler());

        // 创建线程池
        ThreadPoolExecutor executor = new ThreadPoolExecutor(
            config.getCorePoolSize(),
            config.getMaximumPoolSize(),
            config.getKeepAliveTime(),
            config.getTimeUnit(),
            workQueue,
            threadFactory,
            rejectedHandler
        );
        
        // 设置额外属性
        executor.allowCoreThreadTimeOut(config.isAllowCoreThreadTimeOut());
        if (config.isPrestartAllCoreThreads()) {
            executor.prestartAllCoreThreads();
        }
        
        poolMap.put(poolName, executor);
        log.info("成功创建线程池: {}, 核心线程数: {}, 最大线程数: {}, 队列容量: {}", 
            poolName, config.getCorePoolSize(), config.getMaximumPoolSize(), config.getQueueCapacity());
        
        return executor;
    }
    
    /**
     * 获取线程池
     */
    public ThreadPoolExecutor getThreadPool(String poolName) {
        ThreadPoolExecutor executor = poolMap.get(poolName);
        if (executor == null) {
            throw new IllegalArgumentException("线程池 " + poolName + " 不存在");
        }
        return executor;
    }
    
    /**
     * 获取默认线程池
     */
    public ThreadPoolExecutor getDefaultThreadPool() {
        return getThreadPool("default");
    }
    
    /**
     * 更新线程池配置
     */
    public void updateThreadPool(String poolName, int corePoolSize, int maximumPoolSize, int queueCapacity) {
        ThreadPoolExecutor executor = getThreadPool(poolName);
        
        // 更新线程池参数
        executor.setCorePoolSize(corePoolSize);
        executor.setMaximumPoolSize(maximumPoolSize);
        
        // 更新队列容量
        if (executor.getQueue() instanceof ResizableCapacityLinkedBlockIngQueue) {
            ((ResizableCapacityLinkedBlockIngQueue<?>) executor.getQueue()).updateCapacity(queueCapacity);
        }
        
        log.info("成功更新线程池 {}: 核心线程数={}, 最大线程数={}, 队列容量={}", 
            poolName, corePoolSize, maximumPoolSize, queueCapacity);
    }
    
    /**
     * 关闭线程池
     */
    public void shutdownThreadPool(String poolName) {
        ThreadPoolExecutor executor = poolMap.remove(poolName);
        if (executor != null) {
            executor.shutdown();
            try {
                if (!executor.awaitTermination(30, TimeUnit.SECONDS)) {
                    executor.shutdownNow();
                }
            } catch (InterruptedException e) {
                executor.shutdownNow();
                Thread.currentThread().interrupt();
            }
            log.info("线程池 {} 已关闭", poolName);
        }
    }
    
    /**
     * 获取所有线程池名称
     */
    public Set<String> getAllPoolNames() {
        return new HashSet<>(poolMap.keySet());
    }
    
    /**
     * 获取线程池状态信息
     */
    public Map<String, ThreadPoolStatus> getAllThreadPoolStatus() {
        Map<String, ThreadPoolStatus> statusMap = new HashMap<>();
        poolMap.forEach((name, executor) -> {
            statusMap.put(name, new ThreadPoolStatus(executor));
        });
        return statusMap;
    }
    
    /**
     * 创建拒绝策略
     */
    private RejectedExecutionHandler createRejectedExecutionHandler(String handlerType) {
        return switch (handlerType.toUpperCase()) {
            case "ABORT_POLICY" -> new ThreadPoolExecutor.AbortPolicy();
            case "CALLER_RUNS_POLICY" -> new ThreadPoolExecutor.CallerRunsPolicy();
            case "DISCARD_POLICY" -> new ThreadPoolExecutor.DiscardPolicy();
            case "DISCARD_OLDEST_POLICY" -> new ThreadPoolExecutor.DiscardOldestPolicy();
            default -> {
                log.warn("未知的拒绝策略: {}, 使用默认的 CALLER_RUNS_POLICY", handlerType);
                yield new ThreadPoolExecutor.CallerRunsPolicy();
            }
        };
    }
    
    /**
     * 启动监控任务
     */
    private void startMonitorTask() {
        monitorScheduler.scheduleAtFixedRate(() -> {
            try {
                logThreadPoolStatus();
            } catch (Exception e) {
                log.error("监控线程池状态时发生错误", e);
            }
        }, 30, 60, TimeUnit.SECONDS);
    }
    
    /**
     * 记录线程池状态
     */
    private void logThreadPoolStatus() {
        poolMap.forEach((name, executor) -> {
            ThreadPoolStatus status = new ThreadPoolStatus(executor);
            log.debug("线程池 {} 状态: {}", name, status);
        });
    }
    
    /**
     * 销毁时关闭所有线程池
     */
    @PreDestroy
    public void destroy() {
        log.info("开始关闭线程池管理器...");
        
        // 关闭监控调度器
        monitorScheduler.shutdown();
        
        // 关闭所有线程池
        poolMap.forEach((name, executor) -> shutdownThreadPool(name));
        
        log.info("线程池管理器已关闭");
    }
    
    /**
     * 线程池状态信息
     */
    @Data
    public static class ThreadPoolStatus {
        private final int corePoolSize;
        private final int maximumPoolSize;
        private final int activeThreads;
        private final int poolSize;
        private final int queueSize;
        private final int queueRemainingCapacity;
        private final long completedTaskCount;
        private final long totalTaskCount;
        
        public ThreadPoolStatus(ThreadPoolExecutor executor) {
            this.corePoolSize = executor.getCorePoolSize();
            this.maximumPoolSize = executor.getMaximumPoolSize();
            this.activeThreads = executor.getActiveCount();
            this.poolSize = executor.getPoolSize();
            this.queueSize = executor.getQueue().size();
            this.queueRemainingCapacity = executor.getQueue().remainingCapacity();
            this.completedTaskCount = executor.getCompletedTaskCount();
            this.totalTaskCount = executor.getTaskCount();
        }
        
        @Override
        public String toString() {
            return String.format("核心线程数=%d, 最大线程数=%d, 活跃线程数=%d, 池大小=%d, 队列大小=%d, 已完成任务=%d, 总任务数=%d",
                corePoolSize, maximumPoolSize, activeThreads, poolSize, queueSize, completedTaskCount, totalTaskCount);
        }
    }
} 