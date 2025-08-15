# 构建和部署说明

## 项目构建

### 环境要求

- Java 8 或更高版本
- Maven 3.6 或更高版本
- Spring Boot 2.7.x

### 构建步骤

1. **克隆项目**
```bash
git clone <repository-url>
cd flexi-pool
```

2. **编译项目**
```bash
mvn clean compile
```

3. **运行测试**
```bash
mvn test
```

4. **打包项目**
```bash
mvn clean package
```

5. **安装到本地仓库**
```bash
mvn clean install
```

### 构建产物

构建成功后，会在 `target/` 目录下生成以下文件：
- `flexi-pool-1.0-SNAPSHOT.jar` - 主JAR包
- `flexi-pool-1.0-SNAPSHOT-sources.jar` - 源码包
- `flexi-pool-1.0-SNAPSHOT-javadoc.jar` - 文档包

## 部署和使用

### 作为依赖引入

1. **Maven项目**
```xml
<dependency>
    <groupId>org.yks</groupId>
    <artifactId>flexi-pool</artifactId>
    <version>1.0-SNAPSHOT</version>
</dependency>
```

2. **Gradle项目**
```gradle
implementation 'org.yks:flexi-pool:1.0-SNAPSHOT'
```

### 独立运行

1. **运行演示应用**
```bash
mvn spring-boot:run
```

2. **打包后运行**
```bash
java -jar target/flexi-pool-1.0-SNAPSHOT.jar
```

## 配置说明

### 基础配置

```yaml
# application.yml
thread-pool:
  default-config:
    core-pool-size: 5
    maximum-pool-size: 10
    queue-capacity: 100
```

### 多环境配置

```yaml
# application-dev.yml
thread-pool:
  default-config:
    core-pool-size: 2
    maximum-pool-size: 5
    queue-capacity: 50

# application-prod.yml
thread-pool:
  default-config:
    core-pool-size: 10
    maximum-pool-size: 20
    queue-capacity: 500
```

## 监控和运维

### 健康检查

```bash
# 检查应用健康状态
curl http://localhost:8080/api/thread-pool/health

# 检查线程池状态
curl http://localhost:8080/api/thread-pool/status
```

### 日志配置

```yaml
logging:
  level:
    com.yks.common.pm: INFO
    root: WARN
  pattern:
    console: "%d{yyyy-MM-dd HH:mm:ss} [%thread] %-5level %logger{36} - %msg%n"
    file: "%d{yyyy-MM-dd HH:mm:ss} [%thread] %-5level %logger{36} - %msg%n"
  file:
    name: logs/flexi-pool.log
    max-size: 100MB
    max-history: 30
```

### 监控指标

可以通过以下方式获取监控指标：

1. **REST API**
```bash
# 获取所有线程池名称
curl http://localhost:8080/api/thread-pool/names

# 获取指定线程池状态
curl http://localhost:8080/api/thread-pool/status/default
```

2. **Spring Boot Actuator**
```bash
# 健康检查
curl http://localhost:8080/actuator/health

# 应用信息
curl http://localhost:8080/actuator/info
```

## 性能调优

### JVM参数优化

```bash
java -Xms512m -Xmx2g \
     -XX:+UseG1GC \
     -XX:MaxGCPauseMillis=200 \
     -jar flexi-pool-1.0-SNAPSHOT.jar
```

### 线程池参数调优

```yaml
thread-pool:
  default-config:
    # CPU密集型任务
    core-pool-size: 8  # CPU核心数 + 1
    maximum-pool-size: 16
    queue-capacity: 200
  
  pools:
    io-intensive:
      # IO密集型任务
      core-pool-size: 16  # CPU核心数 * 2
      maximum-pool-size: 32
      queue-capacity: 1000
```

## 故障排除

### 常见问题

1. **线程池创建失败**
   - 检查配置参数是否合理
   - 确保核心线程数不大于最大线程数
   - 检查队列容量设置

2. **内存占用过高**
   - 检查队列容量设置
   - 监控线程池状态
   - 适当减少线程池数量

3. **任务执行缓慢**
   - 检查线程池大小
   - 监控队列积压情况
   - 调整拒绝策略

### 调试技巧

1. **启用DEBUG日志**
```yaml
logging:
  level:
    com.yks.common.pm: DEBUG
```

2. **监控线程池状态**
```bash
# 定期检查线程池状态
watch -n 5 'curl -s http://localhost:8080/api/thread-pool/status | jq'
```

3. **性能分析**
```bash
# 使用JProfiler或VisualVM分析线程池性能
```

## 扩展开发

### 自定义配置

```java
@Configuration
public class CustomThreadPoolConfig {
    
    @Bean
    public ThreadPoolProperties customProperties() {
        ThreadPoolProperties properties = new ThreadPoolProperties();
        // 自定义配置
        return properties;
    }
}
```

### 自定义监控

```java
@Component
public class CustomMonitor {
    
    @Scheduled(fixedRate = 60000)
    public void customMonitor() {
        // 自定义监控逻辑
    }
}
```

## 版本管理

### 版本号规范

- `1.0-SNAPSHOT`: 开发版本
- `1.0.0`: 正式版本
- `1.0.1`: 补丁版本
- `1.1.0`: 功能版本

### 发布流程

1. 更新版本号
2. 运行测试套件
3. 构建项目
4. 部署到仓库
5. 更新文档

## 总结

通过合理的配置和部署，这个线程池管理依赖可以为应用提供：
- 高效的线程池管理
- 灵活的配置调整
- 完整的监控能力
- 良好的扩展性

建议在生产环境中：
- 根据实际负载调整线程池参数
- 设置合适的监控告警
- 定期检查性能指标
- 保持配置的合理性 