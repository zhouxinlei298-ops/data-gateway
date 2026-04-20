# Java 21 基础镜像

这是一个基于 Eclipse Temurin 21 的 Java 基础镜像，预配置了优化的 JVM 参数和 Nacos 环境变量。

## 特性

### Java 运行环境
- 基础镜像：`eclipse-temurin:21-jre-jammy`
- 使用 ZGC (Z Garbage Collector) 优化性能
- 预配置的 JVM 参数

### 工具预装
- curl：用于 HTTP 请求和健康检查
- wget：文件下载
- vim：文本编辑器
- net-tools：网络诊断工具
- procps：进程查看工具

### 安全配置
- 使用非 root 用户 `appuser` 运行应用
- 预创建 `/app/logs`、`/app/config` 等目录
- 权限已正确设置

## 构建镜像

```bash
# 进入基础镜像目录
cd docker/base

# 构建镜像
./build.sh

# 或手动构建
docker build -t apollo-java21-base:1.0.0 .
```

## 使用示例

### 1. 运行 Java 应用

```dockerfile
FROM apollo-java21-base:1.0.0

# 复制应用 jar
COPY target/your-app.jar /app/your-app.jar

# 设置健康检查
HEALTHCHECK --interval=30s --timeout=10s --start-period=60s --retries=3 \
  CMD curl -f http://localhost:8090/actuator/health || exit 1

# 启动应用
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar /app/your-app.jar"]
```

### 2. 使用基础镜像运行测试

```bash
# 运行交互式 shell
docker run --rm -it apollo-java21-base:latest

# 查看 JVM 状态
docker run --rm -it apollo-java21-base:latest /app/check_jvm.sh

# 运行带 JVM 参数的应用
docker run --rm -e JAVA_OPTS="-Xmx2g" apollo-java21-base:latest java -version
```

### 3. 自定义 Nacos 配置

```bash
# 运行时覆盖 Nacos 配置
docker run -e NACOS_URL=nacos.example.com:8848 \
           -e NACOS_NAMESPACE=your-namespace \
           apollo-java21-base:latest
```

## 环境变量

### JVM 相关
- `JAVA_OPTS`：预配置的 JVM 参数（包括 ZGC 设置）

### Nacos 相关
- `NACOS_GROUP`：默认 `DEFAULT_GROUP`
- `NACOS_NAMESPACE`：默认 `998b79c4-8597-47ac-851b-b459f2428ad6`
- `NACOS_URL`：默认 `127.0.0.1:8848`
- `NACOS_USERNAME`：Nacos 用户名
- `NACOS_PASSWORD`：Nacos 密码
- `LOADBALANCE_ZONE`：默认 `default`

### 应用相关
- `APP_PORT`：默认 `8090`
- `HEALTH_CHECK_URL`：健康检查 URL，默认 `http://localhost:8090/actuator/health`

## JVM 参数说明

```bash
-Xms1g -Xmx3g                           # 堆内存最小 1GB，最大 3GB
-XX:+UseZGC                             # 使用 Z 垃圾收集器
-XX:MaxGCPauseMillis=30                # GC 最大暂停时间 30ms
-XX:ZAllocationSpikeTolerance=10       # ZGC 分配尖峰容忍度
-XX:+ExitOnOutOfMemoryError            # OOM 时退出 JVM
-XX:HeapDumpOnOutOfMemoryError         # OOM 时生成堆转储
-XX:HeapDumpPath=/app/logs/heapdump.hprof # 堆转储文件路径
-Xlog:gc*:file=/app/logs/gc.log        # GC 日志配置
-Djava.security.egd=file:/dev/./urandom # 使用非阻塞熵源
```

## 日志管理

### GC 日志
- 位置：`/app/logs/gc.log`
- 自动轮转：保留 10 个文件，每个 100MB
- 包含时间戳、JVM 启动时间、GC 级别和标签

### 堆转储
- OOM 时自动生成：`/app/logs/heapdump.hprof`
- 包含完整的堆内存快照，用于事后分析

## 监控脚本

`/app/check_jvm.sh` 提供了通用的 JVM 状态查看功能：
- 检查所有 Java 进程
- 显示 JVM 内存使用情况（jstat）
- 查看堆内存信息（jmap）
- 线程信息快照（jstack）
- GC 日志分析

使用方式：
```bash
docker run --rm -it --entrypoint /app/check_jvm.sh apollo-java21-base:latest
```

## 最佳实践

1. **内存调优**：根据应用需求调整 `-Xms` 和 `-Xmx`
2. **监控**：定期检查 GC 日志和内存使用情况
3. **日志轮转**：配置 logrotate 防止日志文件过大
4. **安全**：保持使用非 root 用户运行应用
5. **健康检查**：确保应用实现了 `/actuator/health` 端点