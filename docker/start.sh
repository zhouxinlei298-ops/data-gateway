#!/bin/bash
# docker/start.sh

# 颜色定义
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
NC='\033[0m' # No Color

ENV=${1:-dev}
PORT=${2:-8090}
PROJECT_ROOT=$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)

echo -e "${GREEN}启动 $ENV 环境...${NC}"

# 检查镜像是否存在
if ! docker image inspect data-gateway:${ENV} &> /dev/null; then
    echo -e "${YELLOW}镜像不存在，先构建镜像...${NC}"
    ./build.sh $ENV
fi

# 停止现有容器
echo -e "${YELLOW}停止现有容器...${NC}"
docker-compose -f docker-compose.$ENV.yml down --remove-orphans

# 启动容器
echo -e "${GREEN}启动服务...${NC}"
docker-compose -f docker-compose.$ENV.yml up -d

# 等待服务启动
echo -e "${YELLOW}等待服务启动...${NC}"
sleep 10

# 检查服务状态
if docker-compose -f docker-compose.$ENV.yml ps | grep -q "Up"; then
    echo -e "${GREEN}服务已启动在端口 $PORT${NC}"
    echo "访问地址: http://localhost:$PORT"
    echo "健康检查: http://localhost:$PORT/actuator/health"
else
    echo -e "${RED}服务启动失败${NC}"
    docker-compose -f docker-compose.$ENV.yml logs data-gateway
    exit 1
fi