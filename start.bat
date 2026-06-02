@echo off
echo ==========================================
echo   人力绩效管理系统 - 本地启动脚本
echo ==========================================

:: Start Backend
echo [1/2] 启动后端服务...
start "HR-Backend" cmd /k "cd /d %~dp0backend && npx tsx src/index.ts"

:: Wait for backend
timeout /t 3 /nobreak > nul

:: Start Frontend
echo [2/2] 启动前端服务...
start "HR-Frontend" cmd /k "cd /d %~dp0frontend && npm run dev"

echo.
echo 系统启动中...
echo 后端: http://localhost:3001
echo 前端: http://localhost:5173
echo 默认账号: admin@company.com / 123456
echo.
pause
