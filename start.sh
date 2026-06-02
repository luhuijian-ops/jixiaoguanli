#!/bin/bash
set -e

echo "=========================================="
echo "  人力绩效管理系统 - 本地启动脚本"
echo "=========================================="

cd "$(dirname "$0")"

# Start Backend
echo "[1/2] 启动后端服务..."
cd backend
nohup npx tsx src/index.ts > ../server.log 2>&1 &
echo $! > ../backend.pid
cd ..

sleep 3

# Start Frontend
echo "[2/2] 启动前端服务..."
cd frontend
nohup npm run dev > ../vite.log 2>&1 &
echo $! > ../frontend.pid
cd ..

echo ""
echo "系统已启动!"
echo "后端: http://localhost:3001"
echo "前端: http://localhost:5173"
echo "默认账号: admin@company.com / 123456"
echo "日志: server.log, vite.log"
