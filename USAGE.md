# 线程池管理依赖使用说明

## 项目概述

这是一个可实时配置的线程池管理依赖，引入后可以自动创建和管理多个线程池，支持通过YAML配置文件进行配置，并提供REST API进行运行时动态调整。

## 核心特性

1. **自动配置**: 引入依赖后自动创建线程池管理器
2. **多线程池支持**: 可以配置多个不同用途的线程池
3. **实时配置**: 支持运行时动态调整线程池参数
4. **监控管理**: 提供完整的线程池状态监控
5. **REST API**: 支持通过HTTP接口管理线程池

## 快速集成

### 1. 添加依赖

```xml
<dependency>
    <groupId>org.yks</groupId>
    <artifactId>flexi-pool</artifactId>
    <version>1.0-SNAPSHOT</version>
</dependency>
```

### 2. 配置文件

在 `application.yml` 中添加配置：

```yaml
thread-pool:
  default-config:
    core-pool-size: 5
    maximum-pool-size: 10
    queue-capacity: 100
    thread-name-prefix: "default-pool"
  
  pools:
    high-priority:
      core-pool-size: 2
      maximum-pool-size: 4
      queue-capacity: 50
      thread-name-prefix: "high-priority-pool"
    
    io-intensive:
      core-pool-size: 10
      maximum-pool-size: 20
      queue-capacity: 500
      thread-name-prefix: "io-intensive-pool"
```

### 3. 使用线程池

```java
@Autowired
private ThreadPoolManager threadPoolManager;

// 使用默认线程池
ThreadPoolExecutor defaultPool = threadPoolManager.getDefaultThreadPool();
defaultPool.submit(() -> {
    // 执行任务
});

// 使用指定线程池
ThreadPoolExecutor highPriorityPool = threadPoolManager.getThreadPool("high-priority");
highPriorityPool.submit(() -> {
    // 执行高优先级任务
});
```

## 配置详解

### 默认配置

`default-config` 定义了默认线程池的参数，所有未指定的参数都会使用这些默认值。

### 自定义线程池

`pools` 下可以定义多个自定义线程池，每个线程池都有自己的名称和配置。

### 配置参数

| 参数 | 说明 | 默认值 |
|------|------|--------|
| `core-pool-size` | 核心线程数 | 5 |
| `maximum-pool-size` | 最大线程数 | 10 |
| `keep-alive-time` | 线程空闲时间 | 60 |
| `time-unit` | 时间单位 | SECONDS |
| `queue-capacity` | 队列容量 | 100 |
| `thread-name-prefix` | 线程名前缀 | "thread-pool" |
| `rejected-execution-handler` | 拒绝策略 | "CALLER_RUNS_POLICY" |
| `allow-core-thread-time-out` | 允许核心线程超时 | false |
| `prestart-all-core-threads` | 预热核心线程 | false |

## API 接口

### 获取线程池信息

```bash
# 获取所有线程池名称
GET /api/thread-pool/names

# 获取所有线程池状态
GET /api/thread-pool/status

# 获取指定线程池状态
GET /api/thread-pool/status/{poolName}
```

### 管理线程池

```bash
# 更新线程池配置
PUT /api/thread-pool/{poolName}/config
Content-Type: application/json

{
  "corePoolSize": 10,
  "maximumPoolSize": 20,
  "queueCapacity": 200
}

# 关闭线程池
DELETE /api/thread-pool/{poolName}

# 健康检查
GET /api/thread-pool/health
```

## 使用场景

### 1. 任务分类处理

```java
@Service
public class TaskService {
    
    @Autowired
    private ThreadPoolManager threadPoolManager;
    
    public void processHighPriorityTask(String task) {
        ThreadPoolExecutor executor = threadPoolManager.getThreadPool("high-priority");
        executor.submit(() -> processTask(task));
    }
    
    public void processIOIntensiveTask(String task) {
        ThreadPoolExecutor executor = threadPoolManager.getThreadPool("io-intensive");
        executor.submit(() -> processIOTask(task));
    }
}
```

### 2. 批量任务处理

```java
public void processBatchTasks(List<String> tasks) {
    ThreadPoolExecutor executor = threadPoolManager.getDefaultThreadPool();
    
    for (String task : tasks) {
        executor.submit(() -> processTask(task));
    }
}
```

### 3. 动态调整配置

```java
// 根据负载动态调整线程池
public void adjustThreadPoolForLoad(String poolName, int load) {
    if (load > 80) {
        // 高负载时增加线程数
        threadPoolManager.updateThreadPool(poolName, 15, 30, 800);
    } else if (load < 20) {
        // 低负载时减少线程数
        threadPoolManager.updateThreadPool(poolName, 5, 15, 200);
    }
}
```

## 监控和调试

### 日志配置

```yaml
logging:
  level:
    com.yks.common.pm: DEBUG
```

### 状态监控

线程池管理器会自动监控所有线程池的状态，包括：
- 活跃线程数
- 池大小
- 队列大小
- 已完成任务数
- 总任务数

### 性能指标

可以通过REST API获取详细的性能指标，用于监控和告警。

## 最佳实践

### 1. 线程池分类

- **CPU密集型**: 核心线程数 = CPU核心数 + 1
- **IO密集型**: 核心线程数 = CPU核心数 * 2
- **高优先级**: 小线程池，避免资源竞争
- **低优先级**: 大队列，允许任务排队

### 2. 队列选择

- **LinkedBlockingQueue**: 无界队列，适合任务量可预测
- **ArrayBlockingQueue**: 有界队列，适合内存敏感
- **SynchronousQueue**: 直接传递，适合任务量少

### 3. 拒绝策略

- **CALLER_RUNS_POLICY**: 适合响应时间要求不高
- **ABORT_POLICY**: 适合需要快速失败检测
- **DISCARD_POLICY**: 适合可以丢弃任务

## 注意事项

1. **资源管理**: 确保线程池数量合理，避免资源耗尽
2. **任务设计**: 任务应该是可中断的，支持优雅关闭
3. **监控告警**: 定期监控线程池状态，设置合适的告警阈值
4. **配置验证**: 确保配置参数合理，核心线程数不大于最大线程数

## 故障排除

### 常见问题

1. **线程池创建失败**: 检查配置参数是否合理
2. **任务执行缓慢**: 检查线程池大小和队列容量
3. **内存占用过高**: 检查队列容量设置
4. **线程泄漏**: 确保任务正确处理异常和中断

### 调试技巧

1. 启用DEBUG日志查看详细信息
2. 使用REST API监控线程池状态
3. 定期检查线程池性能指标
4. 设置合理的监控告警

## 扩展功能

### 自定义拒绝策略

```java
@Component
public class CustomRejectedExecutionHandler implements RejectedExecutionHandler {
    
    @Override
    public void rejectedExecution(Runnable r, ThreadPoolExecutor executor) {
        // 自定义拒绝处理逻辑
        log.warn("任务被拒绝: {}", r);
        // 可以记录日志、发送告警等
    }
}
```

### 自定义监控

```java
@Component
public class CustomThreadPoolMonitor {
    
    @Scheduled(fixedRate = 30000)
    public void monitorThreadPools() {
        // 自定义监控逻辑
        // 可以发送指标到监控系统
    }
}
```

## 总结

这个线程池管理依赖提供了完整的线程池管理解决方案，支持：
- 自动配置和初始化
- 多线程池管理
- 实时配置调整
- 完整的监控接口
- 灵活的扩展能力

通过合理配置和使用，可以显著提升应用的并发处理能力和资源利用率。 