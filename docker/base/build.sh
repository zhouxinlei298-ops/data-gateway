#!/bin/bash

# Java 21 基础镜像构建脚本

set -e

# 镜像名称和标签
IMAGE_NAME="apollo-java21-base"
IMAGE_TAG="1.0.0"
FULL_IMAGE_NAME="${IMAGE_NAME}:${IMAGE_TAG}"

# 构建镜像
echo "🚀 构建 Java 21 基础镜像..."
docker build -t ${FULL_IMAGE_NAME} .

# 构建轻量版本（仅包含基础运行时）
echo "📦 构建 Java 21 基础镜像（轻量版）..."
docker build -t ${IMAGE_NAME}:latest .

echo "✅ 构建完成！"
echo ""
echo "镜像信息："
echo "- 基础镜像: ${FULL_IMAGE_NAME}"
echo "- 轻量版: ${IMAGE_NAME}:latest"
echo ""
echo "测试镜像："
echo "  docker run --rm ${IMAGE_NAME}:latest"
echo ""
echo "查看 JVM 状态："
echo "  docker run --rm -it --entrypoint /app/check_jvm.sh ${IMAGE_NAME}:latest"