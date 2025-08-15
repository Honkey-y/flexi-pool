package com.yks.common.pm.bean;

import lombok.Data;

import java.util.concurrent.TimeUnit;

/**
 * 单个线程池配置
 */
@Data
public class ThreadPoolConfig {

    private final int coreCount = Runtime.getRuntime().availableProcessors();

    /**
     * 核心线程数
     */
    private int corePoolSize = coreCount;

    /**
     * 最大线程数
     */
    private int maximumPoolSize = coreCount * 2;

    /**
     * 线程空闲时间
     */
    private long keepAliveTime = 60L;

    /**
     * 时间单位
     */
    private TimeUnit timeUnit = TimeUnit.SECONDS;

    /**
     * 队列容量
     */
    private int queueCapacity = 100;

    /**
     * 线程名前缀
     */
    private String threadNamePrefix = "thread-pool";

    /**
     * 拒绝策略
     * CALLER_RUNS_POLICY, ABORT_POLICY, DISCARD_POLICY, DISCARD_OLDEST_POLICY
     */
    private String rejectedExecutionHandler = "CALLER_RUNS_POLICY";

    /**
     * 是否允许核心线程超时
     */
    private boolean allowCoreThreadTimeOut = false;

    /**
     * 是否预热核心线程
     */
    private boolean prestartAllCoreThreads = false;

    /**
     * 配置验证
     */
    public boolean isValid() {
        return corePoolSize > 0
                && maximumPoolSize >= corePoolSize
                && keepAliveTime > 0
                && queueCapacity > 0;
    }

    /**
     * 获取配置摘要
     */
    public String getConfigSummary() {
        return String.format("核心线程数=%d, 最大线程数=%d, 队列容量=%d, 拒绝策略=%s",
                corePoolSize, maximumPoolSize, queueCapacity, rejectedExecutionHandler);
    }
}
