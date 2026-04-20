#!/bin/bash
# docker/stop.sh

# 颜色定义
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
NC='\033[0m' # No Color

ENV=${1:-dev}

echo -e "${YELLOW}停止 $ENV 环境...${NC}"

# 停止容器
docker-compose -f docker-compose.$ENV.yml down --remove-orphans

# 清理网络
docker network prune -f 2>/dev/null || true

echo -e "${GREEN}服务已停止${NC}"