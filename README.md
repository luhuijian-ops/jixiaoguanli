# 人力绩效管理系统 (HR Performance Management System)

一套完整的人力绩效管理系统，覆盖员工管理、绩效周期管理、KPI/OKR目标设定、多维度评价、结果计算与可视化报表分析。

## 技术栈

### 后端
- **Runtime**: Node.js 20 + TypeScript
- **Framework**: Express 4
- **ORM**: Prisma + SQLite
- **Auth**: JWT + bcryptjs
- **Validation**: Zod

### 前端
- **Framework**: React 18 + TypeScript
- **Build Tool**: Vite 5
- **UI Library**: Ant Design 5
- **Charts**: ECharts
- **State**: Zustand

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

## 快速开始

### 环境要求
- Node.js >= 18
- npm >= 9

### 安装依赖
```bash
# 后端
cd backend && npm install
npx prisma migrate dev
npx prisma db seed

# 前端
cd frontend && npm install
```

### 启动开发环境
```bash
# Windows
start.bat

# Linux/Mac
chmod +x start.sh && ./start.sh
```

或手动启动：
```bash
# 终端1 - 后端
cd backend && npm run dev

# 终端2 - 前端
cd frontend && npm run dev
```

访问 http://localhost:5173

### 默认账号
| 账号 | 密码 | 角色 |
|------|------|------|
| admin@company.com | 123456 | ADMIN |
| hr@company.com | 123456 | HR |
| tech.manager@company.com | 123456 | MANAGER |

## 构建部署

### 生产构建
```bash
# 后端构建
cd backend && npm run build

# 前端构建
cd frontend && npm run build
```

### Docker 部署
```bash
docker-compose up --build
```

## 项目结构

```
hr-performance-system/
├── backend/
│   ├── src/
│   │   ├── controllers/    # 业务控制器
│   │   ├── middleware/     # 认证/错误处理中间件
│   │   ├── routes/         # 路由定义
│   │   ├── utils/          # JWT/响应工具
│   │   └── index.ts        # 服务入口
│   ├── prisma/
│   │   ├── schema.prisma   # 数据模型
│   │   └── seed.ts         # 种子数据
│   └── tests/              # 测试用例
├── frontend/
│   ├── src/
│   │   ├── components/     # 公共组件
│   │   ├── pages/          # 页面组件
│   │   ├── services/       # API封装
│   │   ├── stores/         # 状态管理
│   │   └── types/          # TypeScript类型
│   └── dist/               # 构建产物
├── docker-compose.yml
├── start.bat / start.sh
└── README.md
```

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
