FROM cngongbao-registry.cn-hangzhou.cr.aliyuncs.com/base/maven:3.9.9-eclipse-temurin-21 AS builder
WORKDIR /build
COPY settings.xml /root/.m2/settings.xml
COPY . .
RUN mvn clean package -DskipTests
RUN find /build -type f -name "data-gateway-server*.jar" \
    ! -name "*original*" \
    | head -n 1 \
    | xargs -I {} cp {} /build/data-gateway-server.jar
    
FROM cngongbao-registry.cn-hangzhou.cr.aliyuncs.com/base/eclipse-temurin:21-jre-jammy-diy-env
WORKDIR /app
COPY --from=builder /build/data-gateway-server.jar /app/data-gateway-server.jar
