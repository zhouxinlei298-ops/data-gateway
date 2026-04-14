FROM cngongbao-registry.cn-hangzhou.cr.aliyuncs.com/base/maven:3.9.9-eclipse-temurin-21 AS builder

WORKDIR /build

COPY pom.xml .
RUN mvn -B -q -e -C -DskipTests dependency:go-offline

COPY src ./src

RUN mvn -B -q clean package -DskipTests

RUN cp data-gateway-server/target/data-gateway-server.jar.jar /build/data-gateway-server.jar


FROM cngongbao-registry.cn-hangzhou.cr.aliyuncs.com/base/eclipse-temurin:21-jre-jammy-diy-env

WORKDIR /app

COPY --from=builder /build/data-gateway-server.jar /app/data-gateway-server.jar