#!/bin/bash
# docker/logs.sh

# 颜色定义
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
NC='\033[0m' # No Color

ENV=${1:-dev}
TAIL_LINES=${2:-100}

echo -e "${GREEN}查看 $ENV 环境日志...${NC}"
docker-compose -f docker-compose.$ENV.yml logs -f --tail=$TAIL_LINES data-gateway