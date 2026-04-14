# 使用官方 Java 21 基础镜像
FROM eclipse-temurin:21-jre-jammy

# 设置工作目录
WORKDIR /app

# 创建必要的目录
RUN mkdir -p /app/logs /app/config /app/temp

# 设置时区
ENV TZ=Asia/Shanghai

# 安装常用工具（用于调试和监控）
RUN apt-get update && apt-get install -y \
    curl \
    wget \
    vim \
    net-tools \
    procps \
    && rm -rf /var/lib/apt/lists/*

# 创建应用用户（非 root 用户更安全）
RUN groupadd -r appuser && useradd -r -g appuser appuser
RUN chown -R appuser:appuser /app
USER appuser

# ★ Insight ─────────────────────────────────────
# 使用 ZGC (Z Garbage Collector) 优化性能：
# - 响应时间低（目标 GC 暂停时间 30ms）
# - 处理大堆内存（支持 TB 级堆）
# - 低 CPU 开销
#─────────────────────────────────────────────────
# 设置 JVM 参数
ENV JAVA_OPTS="-Xms1g -Xmx3g \
               -XX:+UseZGC \
               -XX:MaxGCPauseMillis=30 \
               -XX:ZAllocationSpikeTolerance=10 \
               -XX:+ExitOnOutOfMemoryError \
               -XX:HeapDumpOnOutOfMemoryError \
               -XX:HeapDumpPath=/app/logs/heapdump.hprof \
               -Xlog:gc*:file=/app/logs/gc.log:time,uptime,level,tags \
               -Xlog:gc*:file=/app/logs/gc.log:filecount=10,filesize=100M \
               -Djava.security.egd=file:/dev/./urandom"

# 设置 Nacos 环境变量
ENV NACOS_GROUP=DEFAULT_GROUP
ENV NACOS_NAMESPACE=998b79c4-8597-47ac-851b-b459f2428ad6
ENV NACOS_PASSWORD=
ENV NACOS_URL=127.0.0.1:8848
ENV NACOS_USERNAME=
ENV LOADBALANCE_ZONE=default

# 健康检查命令（在应用启动前可用）
ENV HEALTH_CHECK_URL=http://localhost:8090/actuator/health

# 默认端口（应用可以通过覆盖此变量）
ENV APP_PORT=8090

# JVM 状态监控脚本
COPY <<'EOF' /app/check_jvm.sh
#!/bin/bash
# JVM 健康检查脚本

# 检查 Java 进程是否存在
if pgrep -f "java" > /dev/null; then
    echo "Java process is running"
    echo "Number of Java processes: $(pgrep -f "java" | wc -l)"

    # 获取第一个 Java 进程的 PID
    java_pid=$(pgrep -f "java" | head -1)
    if [ -n "$java_pid" ]; then
        echo "First Java PID: $java_pid"
        echo "JVM Memory Usage (5 samples, 1s interval):"
        jstat -gcutil "$java_pid" 1 5

        echo ""
        echo "Heap Summary:"
        jmap -heap "$java_pid" 2>/dev/null | grep -E "(Heap Configuration|Heap Usage|PSYoungGen|ParOldGen|Eden|Survivor)" || echo "Heap info not available (try with --add-opens java.base/jdk.internal.vm=ALL-UNNAMED)"

        echo ""
        echo "Thread Info:"
        jstack -l "$java_pid" 2>/dev/null | head -20 || echo "Thread dump not available"
    fi

    # 检查 GC 日志
    if [ -f /app/logs/gc.log ]; then
        echo ""
        echo "GC Log Stats:"
        echo "Log file size: $(du -h /app/logs/gc.log | cut -f1)"
        echo "Last 5 GC entries:"
        tail -5 /app/logs/gc.log
    else
        echo ""
        echo "No GC log found at /app/logs/gc.log"
    fi
else
    echo "No Java process found"
    exit 1
fi
EOF

# 日志轮转配置
COPY <<'EOF' /app/logrotate-config
/app/logs/*.log {
    daily
    missingok
    rotate 30
    compress
    delaycompress
    notifempty
    copytruncate
    dateext
    dateformat .%Y%m%d
}
EOF

# 设置脚本执行权限
RUN chmod +x /app/check_jvm.sh

# 默认命令（用于测试基础镜像）
CMD ["echo", "Java 21 Base Image Ready", "&&", "bash"]