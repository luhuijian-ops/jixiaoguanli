# 人力绩效管理系统 (HR Performance Management System)

一套完整的人力绩效管理系统，覆盖员工管理、绩效周期管理、KPI/OKR目标设定、多维度评价、结果计算与可视化报表分析。

## 技术栈

### 后端（Spring Boot 3.x）
- **Framework**: Spring Boot 3.2 + Java 17
- **ORM**: Spring Data JPA (Hibernate)
- **Security**: Spring Security + JWT
- **Validation**: Jakarta Validation
- **Database**: MySQL 8.0
- **Docs**: Swagger / OpenAPI 3

### 前端（Vue 3）
- **Framework**: Vue 3 + TypeScript + Vite 5
- **UI Library**: Element Plus
- **Charts**: ECharts + vue-echarts
- **State**: Pinia
- **HTTP**: Axios

## 功能模块

| 模块 | 功能 |
|------|------|
| 用户认证 | 登录/注册/JWT认证/角色权限控制 |
| 员工管理 | 员工CRUD、部门管理、职级体系 |
| 绩效周期 | 考核周期创建、状态流转、目标管理 |
| 绩效评价 | 自评/上级评/同事评/下级评、多维度打分 |
| 考核结果 | 自动计算总分、等级评定、排名 |
| 报表统计 | 仪表盘、部门对比、等级分布、绩效排名 |

## 角色权限

- `ADMIN` - 系统管理员：全部权限
- `HR` - HR专员：员工/部门/周期管理
- `MANAGER` - 部门主管：评价下属、查看报表
- `EMPLOYEE` - 普通员工：填写目标、自评、查看结果

## 项目结构

```
hr-performance-system/
├── backend-springboot/          # Spring Boot 后端
│   ├── src/main/java/com/hr/performance/
│   │   ├── config/              # SecurityConfig, OpenApiConfig
│   │   ├── controller/          # REST API 控制器
│   │   ├── dto/                 # 请求/响应 DTO
│   │   ├── entity/              # JPA 实体类（7张表）
│   │   ├── exception/           # 全局异常处理
│   │   ├── repository/          # Spring Data JPA 仓库
│   │   ├── security/            # JWT 过滤器
│   │   ├── service/             # 业务逻辑层
│   │   └── util/                # JWT 工具类
│   ├── src/main/resources/
│   │   └── application.yml      # 配置文件
│   ├── src/test/java/           # 单元测试
│   └── pom.xml
├── frontend-vue/                # Vue 3 前端
│   ├── src/
│   │   ├── api/                 # Axios 封装
│   │   ├── router/              # Vue Router
│   │   ├── stores/              # Pinia 状态管理
│   │   └── views/               # 页面组件
│   ├── package.json
│   └── vite.config.ts
├── .idea/                       # IntelliJ IDEA 配置
│   └── runConfigurations/       # 一键启动配置
├── docker-compose.yml
├── start.bat / start.sh
└── README.md
```

## 快速开始

### 环境要求
- Java 17+
- Maven 3.9+
- Node.js 18+
- MySQL 8.0

### 1. 配置数据库

创建 MySQL 数据库：
```sql
CREATE DATABASE hr_performance CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

修改 `backend-springboot/src/main/resources/application.yml`：
```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/hr_performance?useSSL=false&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true
    username: root
    password: 12345678
```

### 2. 启动后端

```bash
cd backend-springboot
mvn spring-boot:run
```

后端服务运行在 `http://localhost:3001`  
Swagger 文档：`http://localhost:3001/swagger-ui.html`

### 3. 启动前端

```bash
cd frontend-vue
npm install
npm run dev
```

前端页面访问 `http://localhost:5173`

### 默认账号

| 账号 | 密码 | 角色 |
|------|------|------|
| admin@company.com | 123456 | ADMIN |
| hr@company.com | 123456 | HR |
| tech.manager@company.com | 123456 | MANAGER |

### 生产构建

```bash
# 后端打包
cd backend-springboot
mvn clean package -DskipTests
java -jar target/performance-backend-1.0.0.jar

# 前端打包
cd frontend-vue
npm run build
# 将 dist/ 目录部署到 Nginx 或静态服务器
```

### Docker 部署

```bash
docker-compose up --build
```

## IntelliJ IDEA 导入

详见 `IDEA导入指南.md`，或简单三步：

1. `File → Open → 选择项目根目录`
2. IDEA 自动识别 `pom.xml` 导入 Maven 依赖
3. 右上角选择 `Spring Boot` 或 `Vue Dev` 配置，点击运行

## API 概览

| 路径 | 方法 | 描述 |
|------|------|------|
| /api/auth/login | POST | 登录 |
| /api/auth/me | GET | 获取当前用户 |
| /api/employees | GET/POST | 员工列表/创建 |
| /api/departments | GET/POST | 部门列表/创建 |
| /api/cycles | GET/POST | 考核周期 |
| /api/goals | GET/POST | 绩效目标 |
| /api/evaluations | GET/POST | 绩效评价 |
| /api/results | GET | 考核结果 |
| /api/dashboard/* | GET | 统计数据 |
