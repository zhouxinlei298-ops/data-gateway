#!/bin/bash
# docker/build.sh

# 颜色定义
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
NC='\033[0m' # No Color

ENV=${1:-dev}
PROJECT_ROOT=$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)

echo -e "${GREEN}构建镜像...${NC}"

# 检查项目是否已编译
if [ ! -f "$PROJECT_ROOT/target/data-gateway.jar" ]; then
    echo -e "${YELLOW}项目未编译，先编译项目...${NC}"
    cd "$PROJECT_ROOT"
    mvn clean package -DskipTests
    if [ $? -ne 0 ]; then
        echo -e "${RED}编译失败${NC}"
        exit 1
    fi
    cd - > /dev/null
fi

# 复制 jar 文件到 docker 目录
echo -e "${YELLOW}复制 jar 文件到 docker 目录...${NC}"
mkdir -p "$PROJECT_ROOT/docker"
cp "$PROJECT_ROOT/target/data-gateway.jar" "$PROJECT_ROOT/docker/"

case $ENV in
  "dev")
    echo -e "${GREEN}构建开发环境镜像...${NC}"
    docker build -f dev/Dockerfile.dev -t data-gateway:dev .
    ;;
  "prod")
    echo -e "${GREEN}构建生产环境镜像...${NC}"
    docker build -f Dockerfile -t data-gateway:latest .
    ;;
  *)
    echo -e "${RED}使用方法: $0 [dev|prod]${NC}"
    exit 1
    ;;
esac

if [ $? -eq 0 ]; then
    echo -e "${GREEN}镜像构建完成${NC}"
    echo "开发环境镜像: data-gateway:dev"
    echo "生产环境镜像: data-gateway:latest"
else
    echo -e "${RED}镜像构建失败${NC}"
    exit 1
fi