# Nacos 配置中心集成说明

## 概述

这个线程池管理依赖支持与Nacos配置中心集成，实现配置的实时更新。当你在Nacos中修改线程池配置时，应用能够自动感知并实时更新线程池参数。

## 集成方式

### 1. 在引入依赖的项目中添加Nacos依赖

```xml
<!-- 在你的项目中添加以下依赖 -->
<dependency>
    <groupId>com.alibaba.cloud</groupId>
    <artifactId>spring-cloud-starter-alibaba-nacos-config</artifactId>
    <version>2021.0.5.0</version>
</dependency>

<dependency>
    <groupId>org.springframework.cloud</groupId>
    <artifactId>spring-cloud-starter-bootstrap</artifactId>
    <version>3.1.8</version>
</dependency>
```

### 2. 配置Nacos连接

在你的项目中创建 `bootstrap.yml` 文件：

```yaml
spring:
  application:
    name: your-application-name
  cloud:
    nacos:
      config:
        server-addr: ${NACOS_SERVER:localhost:8848}
        namespace: ${NACOS_NAMESPACE:}
        group: ${NACOS_GROUP:DEFAULT_GROUP}
        file-extension: yml
        # 启用配置自动刷新
        refresh-enabled: true
        # 配置监听器
        config-long-poll-timeout: 46000
        config-retry-time: 20000
        max-retry: 3
        # 启用配置监听
        enable-remote-sync-config: true
```

### 3. 在Nacos中创建配置

在Nacos配置中心创建配置文件，Data ID为：`your-application-name.yml`

配置内容示例：

```yaml
thread-pool:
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
  
  pools:
    high-priority:
      core-pool-size: 2
      maximum-pool-size: 4
      keep-alive-time: 30
      time-unit: SECONDS
      queue-capacity: 50
      thread-name-prefix: "high-priority-pool"
      rejected-execution-handler: "ABORT_POLICY"
      allow-core-thread-time-out: true
      prestart-all-core-threads: true
    
    io-intensive:
      core-pool-size: 10
      maximum-pool-size: 20
      keep-alive-time: 60
      time-unit: SECONDS
      queue-capacity: 500
      thread-name-prefix: "io-intensive-pool"
      rejected-execution-handler: "CALLER_RUNS_POLICY"
      allow-core-thread-time-out: false
      prestart-all-core-threads: false
```

## 配置实时更新机制

### 1. 自动配置更新

当你在Nacos中修改配置后，依赖会自动检测到配置变化并更新线程池：

- 修改核心线程数
- 修改最大线程数  
- 修改队列容量
- 修改拒绝策略
- 修改线程名前缀等

### 2. 配置更新流程

```
Nacos配置变更 → 配置监听器检测 → 自动更新线程池参数 → 实时生效
```

### 3. 支持的配置项

| 配置项 | 说明 | 是否支持实时更新 |
|--------|------|------------------|
| `core-pool-size` | 核心线程数 | ✅ |
| `maximum-pool-size` | 最大线程数 | ✅ |
| `queue-capacity` | 队列容量 | ✅ |
| `keep-alive-time` | 线程空闲时间 | ✅ |
| `thread-name-prefix` | 线程名前缀 | ✅ |
| `rejected-execution-handler` | 拒绝策略 | ✅ |
| `allow-core-thread-time-out` | 允许核心线程超时 | ✅ |
| `prestart-all-core-threads` | 预热核心线程 | ✅ |

## 使用示例

### 1. 基本使用

```java
@Service
public class TaskService {
    
    @Autowired
    private ThreadPoolManager threadPoolManager;
    
    public void processTask(String task) {
        // 使用默认线程池，配置会自动从Nacos获取
        ThreadPoolExecutor executor = threadPoolManager.getDefaultThreadPool();
        executor.submit(() -> processTask(task));
    }
}
```

### 2. 配置变更示例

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

修改后，线程池会自动更新：
- 核心线程数从5增加到10
- 最大线程数从10增加到20
- 队列容量从100增加到200

### 3. 监控配置更新

```java
@Component
public class ConfigChangeMonitor {
    
    @EventListener
    public void onConfigChange(ContextRefreshedEvent event) {
        // 配置已更新，可以在这里执行一些额外的逻辑
        log.info("配置已更新，线程池参数已调整");
    }
}
```

## 配置刷新API

依赖还提供了手动配置刷新的API接口：

### 1. 手动刷新配置

```bash
POST /api/thread-pool/refresh-config
```

### 2. 查看配置刷新状态

```bash
GET /api/thread-pool/refresh-status
```

### 3. 查看线程池状态

```bash
GET /api/thread-pool/status
```

## 最佳实践

### 1. 配置命名规范

- 使用有意义的线程池名称
- 配置项使用kebab-case命名
- 为不同环境使用不同的namespace

### 2. 配置验证

- 确保核心线程数不大于最大线程数
- 合理设置队列容量，避免内存溢出
- 根据任务类型选择合适的拒绝策略

### 3. 监控告警

- 监控线程池状态变化
- 设置合理的告警阈值
- 记录配置变更日志

### 4. 灰度发布

- 先在测试环境验证配置
- 逐步在生产环境应用
- 保留回滚配置的能力

## 故障排除

### 1. 配置不生效

**可能原因：**
- Nacos连接失败
- 配置文件格式错误
- 配置项名称不匹配

**解决方案：**
- 检查Nacos连接状态
- 验证配置文件格式
- 确认配置项名称

### 2. 配置更新延迟

**可能原因：**
- 网络延迟
- 配置监听器异常
- 线程池更新失败

**解决方案：**
- 检查网络连接
- 查看应用日志
- 手动触发配置刷新

### 3. 线程池创建失败

**可能原因：**
- 配置参数无效
- 资源不足
- 权限问题

**解决方案：**
- 验证配置参数
- 检查系统资源
- 确认应用权限

## 总结

通过集成Nacos配置中心，这个线程池管理依赖提供了：

- **实时配置更新**：配置变更后立即生效
- **零停机更新**：无需重启应用即可调整线程池参数
- **集中配置管理**：所有配置统一在Nacos中管理
- **配置版本控制**：支持配置的版本管理和回滚
- **多环境支持**：通过namespace支持不同环境

这样你就可以在运行时动态调整线程池参数，根据实际负载情况优化应用性能，而无需重新部署应用。 