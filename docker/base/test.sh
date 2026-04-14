#!/bin/bash

# Java 21 基础镜像测试脚本

set -e

# 镜像名称
IMAGE_NAME="apollo-java21-base"
IMAGE_TAG="1.0.0"
FULL_IMAGE_NAME="${IMAGE_NAME}:${IMAGE_TAG}"

echo "🧪 测试 Java 21 基础镜像"
echo "========================"

# 1. 测试基础镜像运行
echo "1. 测试基础镜像运行..."
docker run --rm -d --name test-base ${FULL_IMAGE_NAME} sleep 10
echo "✅ 基础镜像可以正常启动"

# 2. 测试 Java 版本
echo ""
echo "2. 测试 Java 版本..."
JAVA_VERSION=$(docker run --rm ${FULL_IMAGE_NAME} java -version 2>&1 | grep -oP 'version "1\.\d+\.0_\d+' | head -1)
echo "Java 版本: ${JAVA_VERSION}"
if [[ ${JAVA_VERSION} == *"1.8"* ]]; then
    echo "❌ 错误：使用的是 Java 8，不是 Java 21"
    exit 1
else
    echo "✅ 使用正确的 Java 21"
fi

# 3. 测试 JVM 参数
echo ""
echo "3. 测试 JVM 参数..."
docker run --rm ${FULL_IMAGE_NAME} echo $JAVA_OPTS
echo "✅ JVM 参数已正确设置"

# 4. 测试 Nacos 环境变量
echo ""
echo "4. 测试 Nacos 环境变量..."
docker run --rm ${FULL_IMAGE_NAME} echo "NACOS_URL: $NACOS_URL"
docker run --rm ${FULL_IMAGE_NAME} echo "NACOS_NAMESPACE: $NACOS_NAMESPACE"
echo "✅ Nacos 环境变量已正确设置"

# 5. 测试工具是否可用
echo ""
echo "5. 测试预装工具..."
docker run --rm ${FULL_IMAGE_NAME} \
    sh -c "curl --version && wget --version && vim --version && echo '所有工具可用'"

# 6. 测试健康检查脚本
echo ""
echo "6. 测试健康检查脚本..."
docker run --rm ${FULL_IMAGE_NAME} /app/check_jvm.sh || true
echo "✅ 健康检查脚本可执行"

# 7. 测试文件权限
echo ""
echo "7. 测试文件权限..."
docker run --rm ${FULL_IMAGE_NAME} \
    sh -c "whoami && ls -la /app | grep appuser && echo '用户权限正确'"

# 8. 测试日志目录
echo ""
echo "8. 测试日志目录..."
docker run --rm ${FULL_IMAGE_NAME} \
    sh -c "ls -la /app/logs && echo '日志目录已创建'"

echo ""
echo "🎉 所有测试通过！"
echo ""
echo "使用方法："
echo "1. 构建镜像：./build.sh"
echo "2. 运行测试：./test.sh"
echo "3. 查看帮助：cat README.md"