# 环境与启动配置说明

> 项目根目录：`D:\Data\campus-management-system`
> 本文只描述环境与配置现状、启动方式及验证结果，不包含业务实现。

---

## 1. 工具链位置与版本

| 工具 | 实际位置 / 版本 | 说明 |
| --- | --- | --- |
| JDK 17 | `.tools\jdk-17.0.21.1+2`（Microsoft OpenJDK 17.0.21.1 LTS） | 便携版，仅本项目使用 |
| Maven | `.tools\apache-maven-3.10.2\bin\mvn.cmd` | 便携版，不依赖系统 Maven |
| Node.js | 系统安装，`v24.14.0` | 可直接使用 |
| npm | 系统安装，`11.9.0` | 可直接使用 |
| MySQL | Windows 服务 `MySQL80`，8.0.46，端口 3306 | 已创建 `campus` 库 |
| MySQL 客户端 | `C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe` | 未加入 PATH |

> 系统默认 `java` 是 JDK 27。本项目必须使用 JDK 17，原因是 Spring Boot 3.x 以 17 为基线，JDK 27 下 Lombok/字节码兼容性不可控。每次新开 PowerShell 都需要临时设置 `JAVA_HOME`，未修改系统环境变量。

---

## 2. 后端配置

### 2.1 连接配置
配置文件：[backend/src/main/resources/application.yml](../backend/src/main/resources/application.yml)

- 数据库：`jdbc:mysql://localhost:3306/campus`
- 账号：本机 `root`（密码已按用户提供写入配置文件）
- 字符集：`utf8mb4`，时区 `Asia/Shanghai`
- MyBatis-Plus：驼峰映射、主键自增、分页插件（单页上限 200）
- JWT：默认有效期 8 小时；生产环境必须替换密钥

**安全要求**
- `application.yml` 中的数据库密码为本地示例用明文，**不要提交到公开仓库**。
- 生产建议改为环境变量，例如：
  ```yaml
  username: ${DB_USERNAME}
  password: ${DB_PASSWORD}
  ```
  并在启动前注入；JWT secret 同理。

### 2.2 数据库初始化状态
- 已创建数据库 `campus`（utf8mb4）。
- 已执行：
  - [schema.sql](../backend/src/main/resources/db/schema.sql)：17 张表
  - [data.sql](../backend/src/main/resources/db/data.sql)：58 条菜单/权限点、3 个账号、示例业务数据
- 默认账号：
  - `admin / admin123`（超级管理员）
  - `jwadmin / admin123`（教务管理员）
  - `xgadmin / admin123`（学工管理员）
- 如需重建（会清空数据）：
  ```sql
  DROP DATABASE campus;
  CREATE DATABASE campus DEFAULT CHARACTER SET utf8mb4;
  ```
  再依次执行 `schema.sql`、`data.sql`。

### 2.3 构建与启动命令（PowerShell）

**设置本次会话工具链**
```powershell
$env:JAVA_HOME = "D:\Data\campus-management-system\.tools\jdk-17.0.21.1+2"
$env:Path = "$env:JAVA_HOME\bin;D:\Data\campus-management-system\.tools\apache-maven-3.10.2\bin;$env:Path"
```

**构建**
```powershell
cd D:\Data\campus-management-system\backend
mvn clean package -DskipTests
# 产物：target\campus-management-0.1.0.jar
```

**启动后端（开发）**
```powershell
cd D:\Data\campus-management-system\backend
mvn spring-boot:run
```

**启动后端（jar，便于脚本/部署）**
```powershell
$env:JAVA_HOME = "D:\Data\campus-management-system\.tools\jdk-17.0.21.1+2"
& "$env:JAVA_HOME\bin\java.exe" -jar D:\Data\campus-management-system\backend\target\campus-management-0.1.0.jar
```

后端地址：`http://localhost:8080`，接口前缀 `/api`。

**已验证（迁移后在新目录）**
- clean package 成功。
- 连接本机 MySQL 启动成功。
- `admin/admin123` 登录返回 7 个一级菜单、52 个权限码。
- 学生分页总数 8；仪表盘在读学生 7、未缴金额 19000.00。

---

## 3. 前端配置

### 3.1 现状
- 已有：`package.json`、`vite.config.ts`、`tsconfig*.json`、`index.html`、`src/main.ts`、`src/App.vue`、`src/env.d.ts`。
- **尚未实现**：`src/router`、`src/api`、`src/stores`、`src/layout`、`src/components`、`src/views`、`src/styles`。
- 因为 `main.ts` 引用了尚不存在的 `./router` 与 `./styles/index.css`，当前执行 `npm run dev` / `npm run build` 会失败。这是下一步前端基础设施任务的范围，不是环境问题。

### 3.2 开发代理
配置文件：[frontend/vite.config.ts](../frontend/vite.config.ts)

- 前端端口：`5173`
- 代理规则：`/api` → `http://localhost:8080`
- 因此前端代码统一请求 `/api/v1/...`；Vite 代理仍监听 `/api` 并转发，不需要写死后端域名，也不依赖 CORS（开发期仍保留后端 CORS 配置）。

### 3.3 前端依赖安装与启动（基础设施完成后可用）
```powershell
cd D:\Data\campus-management-system\frontend
npm install
npm run dev
```
访问 `http://localhost:5173`。

构建命令：
```powershell
npm run build
# 产物：frontend\dist
```

---

## 4. 一条命令启动前后端（目标方案）

**目标体验**
```powershell
cd D:\Data\campus-management-system
.\scripts\dev.ps1
```
脚本行为设计：
1. 设置本次会话 `JAVA_HOME` 指向 `.tools` 内 JDK 17。
2. 检查 `backend\target\campus-management-0.1.0.jar`，不存在则先 `mvn package -DskipTests`。
3. 后台启动后端，轮询 `localhost:8080` 端口就绪。
4. 检查 `frontend\node_modules`，不存在则 `npm install`。
5. 启动 `npm run dev`。
6. `Ctrl+C` 时同时停止后端与前端进程。

**当前状态**：脚本尚未创建。原因：前端页面与路由尚未实现，前端无法启动；“一条命令起前后端”需要在前端基础设施完成后才能真正验证。前端基础设施属于任务拆分中的 **C1**，完成后立即补 `scripts/dev.ps1` 并做端到端验证。

---

## 5. 可选：H2 本地预览（待确认是否保留）

代码中已存在 `application-demo.yml`（H2 内存库、MySQL 兼容模式、自动执行同一套 SQL），但**是否保留尚未决策**。命令形式：
```powershell
mvn spring-boot:run -Dspring-boot.run.profiles=demo
```
注意：
- 该模式不连接 MySQL，数据每次启动重建，仅用于无数据库环境演示。
- 若用户决定不保留，将移除 `application-demo.yml`、H2 依赖及相关文档说明。

---

## 6. 常见问题

| 现象 | 原因 / 处理 |
| --- | --- |
| `mvn` 不是内部或外部命令 | 使用 `.tools\apache-maven-3.10.2\bin\mvn.cmd`，或把 Maven `bin` 加入本次会话 PATH |
| 启动报 Unsupported class file / Lombok 异常 | 确认 `JAVA_HOME` 指向 JDK 17，而不是系统 JDK 27 |
| 8080 端口被占用 | 修改 `application.yml` 的 `server.port`，或停止占用进程 |
| MySQL 连接失败 | 确认 `MySQL80` 服务运行、端口 3306、`campus` 库已创建；检查 `application.yml` 账号密码 |
| 登录提示账号或密码错误 | 初始化脚本使用 BCrypt，`admin/admin123` 应可直接登录；若改过库需重新导入 `data.sql` |
| 前端 `npm run dev` 报模块找不到 | 当前前端基础设施未完成（缺 router/styles 等），属于预期，待 C1 任务实现 |
| PowerShell 下 Maven 参数被拆分 | 使用本文命令形式；避免 `-D` 参数被 PowerShell 解析异常，可用引号包裹 |
| 中文在 PowerShell 控制台乱码 | 仅为控制台编码问题，接口 JSON 已确认 UTF-8 正常；浏览器端显示不受影响 |

---

## 7. 环境验收清单

- [x] JDK 17 可在 `.tools` 下执行
- [x] Maven 可在 `.tools` 下执行
- [x] `campus` 库存在且 17 张表初始化完成
- [x] 后端在新目录 clean package 成功
- [x] 后端可连接 MySQL，登录/分页/仪表盘接口正常
- [x] Vite 的 `/api` 代理已配置
- [ ] 前端依赖安装与启动（待前端基础设施 C1 完成后）
- [ ] 一条命令启动前后端（待 C1 完成后补脚本并验证）
