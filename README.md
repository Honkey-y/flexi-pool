# Thread Pool Manage

一个可实时配置的线程池管理依赖，支持通过YAML配置文件动态配置多个线程池，并提供REST API进行运行时配置调整。**支持Nacos配置中心集成，实现配置的实时更新。**

## 特性

- 🚀 **自动配置**: 引入依赖后自动配置线程池管理器
- ⚡ **实时配置**: 支持运行时动态调整线程池参数
- 🔧 **多线程池**: 支持配置多个不同用途的线程池
- 📊 **监控管理**: 提供线程池状态监控和管理接口
- 🎯 **灵活配置**: 支持多种拒绝策略和线程池参数
- 🔄 **热更新**: 支持队列容量、核心线程数等参数的热更新
- 🌐 **Nacos集成**: 支持Nacos配置中心，配置变更实时生效

## 快速开始

### 1. 引入依赖

```xml
<dependency>
    <groupId>org.yks</groupId>
    <artifactId>flexi-pool</artifactId>
    <version>1.0-SNAPSHOT</version>
</dependency>
```

### 2. 配置文件

在 `application.yml` 中配置线程池：

```yaml
thread-pool:
  # 默认线程池配置
  default-config:
    core-pool-size: 5
    maximum-pool-size: 10
    keep-alive-time: 60
    time-unit: SECONDS
    queue-capacity: 100
    thread-name-prefix: "default-pool"
    rejected-execution-handler: "CALLER_RUNS_POLICY"
    allow-core-thread-time-out: false
    prestart-all-core-threads: false
  
  # 自定义线程池配置
  pools:
    # 高优先级任务线程池
    high-priority:
      core-pool-size: 2
      maximum-pool-size: 4
      queue-capacity: 50
      thread-name-prefix: "high-priority-pool"
      rejected-execution-handler: "ABORT_POLICY"
    
    # IO密集型任务线程池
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

## Nacos 配置中心集成

### 支持实时配置更新

当你在Nacos中修改线程池配置时，应用能够自动感知并实时更新线程池参数，无需重启应用。

**配置更新流程：**
```
Nacos配置变更 → 自动检测 → 实时更新线程池 → 立即生效
```

**支持的实时更新配置项：**
- ✅ 核心线程数 (`core-pool-size`)
- ✅ 最大线程数 (`maximum-pool-size`)  
- ✅ 队列容量 (`queue-capacity`)

### 集成方式

1. **添加Nacos依赖**（在你的项目中）
2. **配置Nacos连接**
3. **在Nacos中创建配置**
4. **配置自动生效**

详细集成说明请参考：[Nacos集成文档](NACOS_INTEGRATION.md)

## 配置参数说明

### ThreadPoolConfig 配置项

| 参数 | 类型 | 默认值 | 说明 | 实时更新 |
|------|------|--------|------|------|
| `core-pool-size` | int | 5 | 核心线程数 | ✅    |
| `maximum-pool-size` | int | 10 | 最大线程数 | ✅    |
| `keep-alive-time` | long | 60 | 线程空闲时间 | ❌    |
| `time-unit` | TimeUnit | SECONDS | 时间单位 | ❌    |
| `queue-capacity` | int | 100 | 队列容量 | ✅    |
| `thread-name-prefix` | String | "thread-pool" | 线程名前缀 | ❌    |
| `rejected-execution-handler` | String | "CALLER_RUNS_POLICY" | 拒绝策略 | ❌    |
| `allow-core-thread-time-out` | boolean | false | 是否允许核心线程超时 | ❌    |
| `prestart-all-core-threads` | boolean | false | 是否预热核心线程 | ❌    |

### 拒绝策略选项

- `CALLER_RUNS_POLICY`: 由调用线程执行任务
- `ABORT_POLICY`: 抛出异常拒绝任务
- `DISCARD_POLICY`: 丢弃任务，不抛出异常
- `DISCARD_OLDEST_POLICY`: 丢弃队列中最旧的任务

## REST API

### 获取线程池信息
```http
GET /api/thread-pool/names
GET /api/thread-pool/status
GET /api/thread-pool/status/{poolName}
```

### 管理线程池
```http
PUT /api/thread-pool/{poolName}/config
DELETE /api/thread-pool/{poolName}
```

### 配置刷新
```http
POST /api/thread-pool/refresh-config
GET /api/thread-pool/refresh-status
```

### 健康检查
```http
GET /api/thread-pool/health
```

## 使用示例

### 基本使用

```java
@Component
public class TaskService {
    
    @Autowired
    private ThreadPoolManager threadPoolManager;
    
    public void processTask(String taskData) {
        ThreadPoolExecutor executor = threadPoolManager.getDefaultThreadPool();
        
        executor.submit(() -> {
            // 处理任务逻辑
            processTaskData(taskData);
        });
    }
}
```

### 动态配置更新

```java
// 运行时更新线程池配置
threadPoolManager.updateThreadPool("io-intensive", 15, 25, 600);
```

### 批量任务处理

```java
public void processBatchTasks(List<String> tasks) {
    ThreadPoolExecutor executor = threadPoolManager.getThreadPool("io-intensive");
    
    for (String task : tasks) {
        executor.submit(() -> processTask(task));
    }
}
```

### Nacos配置变更示例

**初始配置：**
```yaml
thread-pool:
  default-config:
    core-pool-size: 5
    maximum-pool-size: 10
    queue-capacity: 100
```

**修改后的配置：**
```yaml
thread-pool:
  default-config:
    core-pool-size: 10      # 从5改为10
    maximum-pool-size: 20   # 从10改为20
    queue-capacity: 200     # 从100改为200
```

修改后，线程池会自动更新并立即生效！

## 监控和运维

### 线程池状态监控

线程池管理器会自动监控所有线程池的状态，包括：
- 活跃线程数
- 池大小
- 队列大小
- 已完成任务数
- 总任务数

### 配置变更监控

- 自动检测配置变化
- 实时更新线程池参数
- 配置变更日志记录
- 支持手动配置刷新

### 日志配置

配置日志级别为 DEBUG 可以查看详细的线程池状态信息：

```yaml
logging:
  level:
    com.yks.common.pm: DEBUG
```

### 性能指标

可以通过REST API获取详细的性能指标，用于监控和告警。

## 最佳实践

### 1. 线程池分类

- **CPU密集型任务**: 核心线程数 = CPU核心数 + 1
- **IO密集型任务**: 核心线程数 = CPU核心数 * 2
- **高优先级任务**: 使用较小的线程池，避免资源竞争
- **低优先级任务**: 使用较大的队列，允许任务排队

### 2. 队列选择

- **LinkedBlockingQueue**: 无界队列，适合任务量可预测的场景
- **ArrayBlockingQueue**: 有界队列，适合内存敏感的场景
- **SynchronousQueue**: 直接传递队列，适合任务量较少的场景

### 3. 拒绝策略

- **CALLER_RUNS_POLICY**: 适合对响应时间要求不高的场景
- **ABORT_POLICY**: 适合需要快速失败检测的场景
- **DISCARD_POLICY**: 适合可以丢弃任务的场景

### 4. Nacos集成最佳实践

- 使用有意义的线程池名称
- 配置项使用kebab-case命名
- 为不同环境使用不同的namespace
- 合理设置配置刷新间隔

## 注意事项

1. **线程池关闭**: 应用关闭时会自动关闭所有线程池
2. **配置验证**: 确保配置的核心线程数不大于最大线程数
3. **资源监控**: 定期监控线程池状态，避免资源耗尽
4. **任务设计**: 任务应该是可中断的，支持优雅关闭
5. **Nacos连接**: 确保Nacos服务可用，配置监听才能正常工作

## 故障排除

### 常见问题

1. **线程池创建失败**: 检查配置参数是否合理
2. **任务执行缓慢**: 检查线程池大小和队列容量
3. **内存占用过高**: 检查队列容量设置
4. **线程泄漏**: 确保任务正确处理异常和中断
5. **配置不生效**: 检查Nacos连接和配置格式

### 调试技巧

1. 启用DEBUG日志查看详细信息
2. 使用REST API监控线程池状态
3. 定期检查线程池性能指标
4. 设置合理的监控告警
5. 检查Nacos配置中心状态

## 版本历史

- **1.0-SNAPSHOT**: 初始版本，支持基本的线程池管理和动态配置
- **新增**: Nacos配置中心集成，支持配置实时更新

## 许可证

本项目采用 MIT 许可证。 