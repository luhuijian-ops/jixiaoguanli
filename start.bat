@echo off
echo ==========================================
echo   人力绩效管理系统 - 本地启动脚本
echo   (Spring Boot + Vue 3)
echo ==========================================

echo [1/2] 启动 Spring Boot 后端...
cd /d %~dp0backend-springboot
start "HR-Backend" cmd /k "mvn spring-boot:run"

timeout /t 15 /nobreak > nul

echo [2/2] 启动 Vue 前端...
cd /d %~dp0frontend-vue
start "HR-Frontend" cmd /k "npm run dev"

echo.
echo 系统启动中...
echo 后端 API:   http://localhost:3001
echo 前端页面: http://localhost:5173
echo Swagger文档: http://localhost:3001/swagger-ui.html
echo 默认账号: admin@company.com / 123456
echo.
pause
