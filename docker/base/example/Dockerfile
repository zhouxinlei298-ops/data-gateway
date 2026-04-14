# 使用 Java 21 基础镜像
FROM apollo-java21-base:1.0.0

# 应用信息
ENV APP_NAME=data-gateway
ENV APP_VERSION=1.0.0

# 复制应用 jar 包（假设构建在父目录中）
COPY ../../target/${APP_NAME}.jar /app/${APP_NAME}.jar

# 创建日志目录（基础镜像已创建，这里仅为示例）
RUN mkdir -p /app/logs/application

# 设置应用特定的环境变量（如需要）
ENV SPRING_PROFILES_ACTIVE=prod
ENV SERVER_PORT=8090

# 健康检查（覆盖基础镜像的默认检查）
HEALTHCHECK --interval=30s --timeout=10s --start-period=60s --retries=3 \
  CMD curl -f http://localhost:${SERVER_PORT}/actuator/health || exit 1

# 暴露端口
EXPOSE ${SERVER_PORT}

# 启动应用
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar /app/${APP_NAME}.jar"]

# 开发环境 Dockerfile（可选）
# FROM apollo-java21-base:1.0.0
# ENV JAVA_OPTS="-Xms256m -Xmx1g -XX:+UseG1GC ..."
# ENV NACOS_URL=172.16.200.201:8848
# ENV SPRING_PROFILES_ACTIVE=dev
# EXPOSE 8090 5005
# CMD ["mvn", "spring-boot:run"]