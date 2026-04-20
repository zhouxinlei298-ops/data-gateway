# 使用官方 Java 21 基础镜像
FROM eclipse-temurin:21-jre-jammy

# 设置工作目录
WORKDIR /app

# 创建应用目录
RUN mkdir -p /app/logs /app/config

# 设置时区
ENV TZ=Asia/Shanghai

# 安装 curl（用于健康检查）
RUN apt-get update && apt-get install -y curl && rm -rf /var/lib/apt/lists/*

# 复制配置文件
COPY config/ /app/config/

# 复制应用jar包
COPY target/data-gateway.jar /app/data-gateway.jar

# 创建应用用户
RUN groupadd -r appuser && useradd -r -g appuser appuser
RUN chown -R appuser:appuser /app
USER appuser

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

# 健康检查
HEALTHCHECK --interval=30s --timeout=10s --start-period=60s --retries=3 \
  CMD curl -f http://localhost:8090/actuator/health || exit 1

# 暴露端口
EXPOSE 8090

# 启动应用
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar /app/data-gateway.jar"]
