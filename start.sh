#!/bin/bash

set -e

echo "========================================"
echo "  连锁便利店休闲卡座调配追溯系统启动脚本"
echo "========================================"

if [ ! -f ".env" ]; then
    echo "错误：.env 文件不存在，请先创建配置文件"
    exit 1
fi

echo ""
echo "1. 检查端口占用情况..."
PORTS=$(grep -E "(FRONTEND_PORT|BACKEND_PORT|MYSQL_PORT|REDIS_PORT)" .env | cut -d'=' -f2)

for PORT in $PORTS; do
    if lsof -Pi :$PORT -sTCP:LISTEN -t >/dev/null 2>&1; then
        echo "  ⚠️  端口 $PORT 被占用"
        PID=$(lsof -Pi :$PORT -sTCP:LISTEN -t)
        echo "     占用进程: $PID - $(ps -p $PID -o comm= 2>/dev/null || echo "unknown")"
    else
        echo "  ✅ 端口 $PORT 可用"
    fi
done

echo ""
echo "2. 验证后端编译..."
cd backend
if mvn compile -q; then
    echo "  ✅ 后端编译通过"
else
    echo "  ❌ 后端编译失败"
    exit 1
fi
cd ..

echo ""
echo "3. 验证前端构建..."
cd frontend
if npm ci && npm run build; then
    echo "  ✅ 前端构建通过"
else
    echo "  ❌ 前端构建失败"
    exit 1
fi
cd ..

echo ""
echo "4. Docker 构建启动..."
docker compose up -d --build

echo ""
echo "5. 等待服务启动..."
sleep 10

echo ""
echo "6. 验证服务..."

FRONTEND_PORT=$(grep FRONTEND_PORT .env | cut -d'=' -f2)

echo ""
echo "  前端验证 (localhost):"
curl -s -o /dev/null -w "  HTTP 状态码: %{http_code}\n" http://localhost:$FRONTEND_PORT

echo ""
echo "  前端验证 (127.0.0.1):"
curl -s -o /dev/null -w "  HTTP 状态码: %{http_code}\n" http://127.0.0.1:$FRONTEND_PORT

echo ""
echo "========================================"
echo "  启动完成"
echo "========================================"
echo ""
echo "  前端地址: http://localhost:$FRONTEND_PORT"
echo "  后端 API: http://localhost:$(grep BACKEND_PORT .env | cut -d'=' -f2)/api"
echo ""