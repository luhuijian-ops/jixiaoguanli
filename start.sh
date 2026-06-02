#!/bin/bash
set -e

echo "=========================================="
echo "  人力绩效管理系统 - 本地启动脚本"
echo "  (Spring Boot + Vue 3)"
echo "=========================================="

cd "$(dirname "$0")"

# Start Spring Boot Backend
echo "[1/2] 启动 Spring Boot 后端..."
cd backend-springboot
nohup mvn spring-boot:run > ../springboot.log 2>&1 &
echo $! > ../backend.pid
cd ..

echo "等待后端启动 (15秒)..."
sleep 15

# Start Vue Frontend
echo "[2/2] 启动 Vue 前端..."
cd frontend-vue
nohup npm run dev > ../vue.log 2>&1 &
echo $! > ../frontend.pid
cd ..

echo ""
echo "系统已启动!"
echo "后端 API:      http://localhost:3001"
echo "前端页面:    http://localhost:5173"
echo "Swagger文档: http://localhost:3001/swagger-ui.html"
echo "默认账号:    admin@company.com / 123456"
echo "日志文件:    springboot.log, vue.log"
