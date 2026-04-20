#!/bin/bash
# docker/clean.sh

# 颜色定义
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
NC='\033[0m' # No Color

echo -e "${YELLOW}清理镜像和容器...${NC}"

# 停止并删除所有容器
docker-compose -f docker-compose.dev.yml down -v --remove-orphans 2>/dev/null || true
docker-compose -f docker-compose.prod.yml down -v --remove-orphans 2>/dev/null || true
docker-compose -f docker-compose.local.yml down -v --remove-orphans 2>/dev/null || true

# 删除相关镜像
docker rmi data-gateway:dev data-gateway:latest 2>/dev/null || true

# 清理悬空镜像
docker system prune -f

echo -e "${GREEN}清理完成${NC}"