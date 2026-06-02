# IntelliJ IDEA 导入与运行指南

## 环境要求

| 工具 | 版本 | 说明 |
|------|------|------|
| IntelliJ IDEA | 2023.3+ | Ultimate 或 Community 均可 |
| JDK | 17+ | Spring Boot 3.x 要求 |
| Maven | 3.9+ | IDEA 内置或独立安装 |
| Node.js | 18+ | Vue 前端运行环境 |
| MySQL | 8.0+ | 数据库服务 |

## 项目导入步骤

### 1. 克隆/打开项目

```bash
# 方式一：直接打开已有目录
File -> Open -> 选择 D:\AIcode\jixiao 文件夹

# 方式二：从Git导入
File -> New -> Project from Version Control -> 选择Git，填入仓库地址
```

### 2. IDEA自动识别模块

打开项目后，IDEA会自动识别以下模块：

| 模块 | 类型 | 路径 |
|------|------|------|
| `jixiao` | 根项目 | `./` |
| `performance-backend` | Maven/Spring Boot | `./backend-springboot/` |
| `frontend-vue` | Node.js/Web | `./frontend-vue/` |

**如果未自动识别**，手动添加：
```
File -> Project Structure -> Modules -> + -> Import Module -> 选择 backend-springboot/pom.xml
```

### 3. 配置JDK

```
File -> Project Structure -> Project -> Project SDK -> 选择 JDK 17
```

如果没有JDK 17：
```
File -> Project Structure -> SDKs -> + -> Download JDK -> 选择版本17，Vendor选择Eclipse Temurin或Oracle
```

### 4. 配置Maven

```
File -> Settings -> Build, Execution, Deployment -> Build Tools -> Maven
- Maven home path: 使用IDEA捆绑的Maven或自定义路径
- User settings file: 默认即可
- Local repository: 默认即可
```

### 5. Maven自动导入依赖

打开 `backend-springboot/pom.xml`，IDEA会提示"Maven projects need to be imported"，点击 **Import Changes**。

或手动触发：
```
右键点击 pom.xml -> Maven -> Reload Project
```

### 6. 启用Lombok插件

```
File -> Settings -> Plugins -> 搜索 "Lombok" -> 安装并重启IDEA

File -> Settings -> Build, Execution, Deployment -> Compiler -> Annotation Processors -> 勾选 "Enable annotation processing"
```

### 7. 配置Node.js（前端）

```
File -> Settings -> Languages & Frameworks -> Node.js
- Node interpreter: 选择已安装的Node.js路径
```

### 8. 安装Vue插件（可选但推荐）

```
File -> Settings -> Plugins -> Marketplace -> 搜索 "Vue.js" -> 安装
```

---

## 数据库配置

### 创建MySQL数据库

```sql
CREATE DATABASE hr_performance CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

### 修改连接配置

打开 `backend-springboot/src/main/resources/application.yml`：

```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/hr_performance?useSSL=false&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true
    username: root
    password: 12345678   # 修改为你的MySQL密码
```

---

## 运行项目

### 方式一：使用预设的运行配置

IDEA已预配置以下运行配置，直接在右上角选择后点击运行：

| 配置名 | 说明 |
|--------|------|
| `Spring Boot` | 启动Spring Boot后端（端口3001）|
| `Vue Dev` | 启动Vue前端开发服务器（端口5173）|
| `Node Backend` | 启动Node.js后端（用于调试原始版本）|

### 方式二：手动运行后端

```
1. 打开 backend-springboot/src/main/java/com/hr/performance/PerformanceApplication.java
2. 右键点击类名 -> Run 'PerformanceApplication'
3. 或点击类名旁的绿色箭头
```

### 方式三：手动运行前端

```
1. 打开 frontend-vue 目录
2. 打开 Terminal（Alt+F12）
3. 执行：npm install && npm run dev
```

---

## 验证运行状态

| 服务 | 地址 | 预期结果 |
|------|------|----------|
| Spring Boot | http://localhost:3001/health | `{"status":"ok"}` |
| Vue前端 | http://localhost:5173 | 登录页面 |
| Swagger文档 | http://localhost:3001/swagger-ui.html | API文档界面 |

**测试账号**：`admin@company.com` / `123456`

---

## 常见问题

### Q1: Maven依赖下载失败
```
File -> Settings -> Build Tools -> Maven -> 勾选 "Always update snapshots"
右键 pom.xml -> Maven -> Reimport
```

### Q2: Lombok注解不生效
```
1. 确认已安装Lombok插件
2. File -> Settings -> Compiler -> Annotation Processors -> 勾选启用
3. Build -> Rebuild Project
```

### Q3: MySQL连接失败
```
1. 确认MySQL服务已启动
2. 检查 application.yml 中的密码是否正确
3. 确认数据库 hr_performance 已创建
4. 如果是MySQL 8.0，确认驱动类名是 com.mysql.cj.jdbc.Driver
```

### Q4: Vue前端无法识别Element Plus类型
```
在 frontend-vue 目录下执行：npm install
```

### Q5: 端口被占用
```
# Spring Boot端口冲突
修改 application.yml 中的 server.port

# Vue端口冲突
修改 vite.config.ts 中的 server.port
```

---

## 调试技巧

### Spring Boot调试
```
1. 在代码左侧点击设置断点
2. 使用 Debug 模式运行（Shift+F9）
3. JPA SQL日志在控制台查看（show-sql: true）
```

### Vue前端调试
```
1. Chrome安装 Vue.js devtools 扩展
2. 使用浏览器F12开发者工具
3. Network面板查看API请求
```

### 同时调试前后端
```
1. IDEA中启动Spring Boot（Debug模式）
2. Terminal中启动Vue前端
3. 在Chrome中打开 http://localhost:5173
4. 前后端断点均可生效
```

---

## 项目结构（IDEA视图）

```
jixiao/
├── .idea/                      # IDEA配置（已预设）
│   ├── runConfigurations/      # 运行配置
│   │   ├── Spring_Boot.xml
│   │   ├── Vue_Dev.xml
│   │   └── Node_Backend.xml
│   └── ...
├── backend-springboot/         # Spring Boot后端
│   ├── src/main/java/
│   ├── src/main/resources/
│   ├── src/test/java/
│   └── pom.xml
├── frontend-vue/               # Vue 3前端
│   ├── src/
│   ├── index.html
│   ├── package.json
│   └── vite.config.ts
├── backend/                    # Node.js后端（原始版本）
│   ├── src/
│   ├── prisma/
│   └── package.json
└── README.md
```

---

## 快捷键速查

| 操作 | Windows/Linux | Mac |
|------|---------------|-----|
| 运行 | Shift + F10 | Ctrl + R |
| 调试 | Shift + F9 | Ctrl + D |
| 停止 | Ctrl + F2 | Cmd + F2 |
| 查找文件 | Ctrl + Shift + N | Cmd + Shift + O |
| 全局搜索 | Shift + Shift | Shift + Shift |
| 终端 | Alt + F12 | Opt + F12 |
| 最近文件 | Ctrl + E | Cmd + E |
| 重构重命名 | Shift + F6 | Shift + F6 |
| 格式化代码 | Ctrl + Alt + L | Cmd + Opt + L |
