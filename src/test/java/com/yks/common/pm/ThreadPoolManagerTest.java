package com.yks.common.pm;

import com.yks.common.pm.bean.ThreadPoolConfig;
import com.yks.common.pm.config.ThreadPoolProperties;
import com.yks.common.pm.manager.ThreadPoolManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.Set;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * ThreadPoolManager 测试类
 */
@SpringBootTest(classes = DemoApplication.class)
public class ThreadPoolManagerTest {

    @Autowired
    private ThreadPoolManager threadPoolManager;
    private ThreadPoolProperties properties;

    @BeforeEach
    void setUp() {
        // 在Spring测试环境中，依赖会自动注入
        // 这里我们只需要准备测试数据
    }
    
    @Test
    void testCreateDefaultThreadPool() {
        // 测试默认线程池创建
        ThreadPoolExecutor defaultPool = threadPoolManager.getDefaultThreadPool();
        assertNotNull(defaultPool);
        assertEquals(5, defaultPool.getCorePoolSize());
        assertEquals(10, defaultPool.getMaximumPoolSize());
    }
    
    @Test
    void testCreateCustomThreadPool() {
        // 测试自定义线程池创建
        ThreadPoolConfig config = createCustomConfig();
        ThreadPoolExecutor customPool = threadPoolManager.createThreadPool("custom", config);
        
        assertNotNull(customPool);
        assertEquals(2, customPool.getCorePoolSize());
        assertEquals(4, customPool.getMaximumPoolSize());
        assertEquals(50, customPool.getQueue().remainingCapacity());
    }
    
    @Test
    void testUpdateThreadPool() {
        // 测试线程池配置更新
        ThreadPoolExecutor pool = threadPoolManager.getDefaultThreadPool();
        int originalCoreSize = pool.getCorePoolSize();
        
        threadPoolManager.updateThreadPool("default", 8, 15, 150);
        
        assertEquals(8, pool.getCorePoolSize());
        assertEquals(15, pool.getMaximumPoolSize());
        assertEquals(150, pool.getQueue().remainingCapacity());
    }
    
    @Test
    void testGetAllPoolNames() {
        // 测试获取所有线程池名称
        threadPoolManager.createThreadPool("test1", createCustomConfig());
        threadPoolManager.createThreadPool("test2", createCustomConfig());
        
        Set<String> poolNames = threadPoolManager.getAllPoolNames();
        assertTrue(poolNames.contains("default"));
        assertTrue(poolNames.contains("test1"));
        assertTrue(poolNames.contains("test2"));
    }
    
    @Test
    void testThreadPoolStatus() {
        // 测试线程池状态获取
        Map<String, ThreadPoolManager.ThreadPoolStatus> statusMap = threadPoolManager.getAllThreadPoolStatus();
        assertNotNull(statusMap);
        assertTrue(statusMap.containsKey("default"));
        
        ThreadPoolManager.ThreadPoolStatus status = statusMap.get("default");
        assertEquals(5, status.getCorePoolSize());
        assertEquals(10, status.getMaximumPoolSize());
    }
    
    @Test
    void testShutdownThreadPool() {
        // 测试线程池关闭
        threadPoolManager.createThreadPool("test-shutdown", createCustomConfig());
        assertTrue(threadPoolManager.getAllPoolNames().contains("test-shutdown"));
        
        threadPoolManager.shutdownThreadPool("test-shutdown");
        assertFalse(threadPoolManager.getAllPoolNames().contains("test-shutdown"));
    }
    
    @Test
    void testTaskExecution() throws InterruptedException {
        // 测试任务执行
        ThreadPoolExecutor pool = threadPoolManager.getDefaultThreadPool();
        
        // 提交任务
        pool.submit(() -> {
            try {
                TimeUnit.MILLISECONDS.sleep(100);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });
        
        // 等待任务完成
        TimeUnit.MILLISECONDS.sleep(200);
        
        assertTrue(pool.getCompletedTaskCount() > 0);
    }
    
    private ThreadPoolConfig createDefaultConfig() {
        ThreadPoolConfig config = new ThreadPoolConfig();
        config.setCorePoolSize(5);
        config.setMaximumPoolSize(10);
        config.setKeepAliveTime(60L);
        config.setTimeUnit(TimeUnit.SECONDS);
        config.setQueueCapacity(100);
        config.setThreadNamePrefix("default-pool");
        config.setRejectedExecutionHandler("CALLER_RUNS_POLICY");
        return config;
    }
    
    private ThreadPoolConfig createCustomConfig() {
        ThreadPoolConfig config = new ThreadPoolConfig();
        config.setCorePoolSize(2);
        config.setMaximumPoolSize(4);
        config.setKeepAliveTime(30L);
        config.setTimeUnit(TimeUnit.SECONDS);
        config.setQueueCapacity(50);
        config.setThreadNamePrefix("custom-pool");
        config.setRejectedExecutionHandler("ABORT_POLICY");
        return config;
    }
} 