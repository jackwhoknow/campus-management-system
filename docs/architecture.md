# 综合性大学校园管理系统 — 架构设计与代码说明

> 版本：v0.1（示例骨架）　日期：2026-12-08
> 项目位置：`D:\Data\campus-management-system`
> 定位：面向综合性大学的通用校园管理骨架。先完成架构、数据库、主流程与基础页面，后续按学校实际需求做模块定制。

---

## 1. 范围与目标

### 1.1 本期范围
| 模块 | 本期内容 |
| --- | --- |
| 登录 / 首页 | 账号登录、JWT 鉴权、动态菜单、仪表盘统计 |
| 系统管理 | 用户、角色、菜单（含 RBAC 权限分配） |
| 学生管理 | 学生档案；院系 / 专业 / 班级组织架构 |
| 教务管理 | 课程、开课（教学班）、选课、成绩录入 |
| 人事管理 | 教师档案 |
| 宿舍 / 学工（精简） | 楼栋、房间、住宿分配 |
| 财务学费（精简） | 学费 / 住宿费账单 |

### 1.2 非目标
- 不做完整业务闭环（如排课算法、收费对账、审批流、消息通知），仅提供可扩展骨架。
- 不引入微服务、消息队列、缓存中间件，单体和单库即可支撑示例与中小规模校级系统。
- 本地开发已接入本机 MySQL（`campus` 库）；建表与初始化脚本、连接配置均已就绪，部署到其他环境时替换连接信息。

---

## 2. 技术栈与环境说明

| 层 | 选型 |
| --- | --- |
| 后端 | Spring Boot 3.3.x、Java 17、MyBatis-Plus 3.5.x、MySQL 8、JWT（jjwt 0.12.x）、BCrypt |
| 前端 | Vue 3.5、TypeScript、Vite 5、Element Plus 2.x、Pinia、Vue Router、Axios |
| 数据库 | MySQL 8（开发预览可用内置 H2 demo profile，不接触真实库） |

### 2.1 本机环境检查结论
- 本机 `java` 为 **JDK 27**，没有 JDK 17，也没有 Maven；Node `v24.14.0`、npm `11.9.0` 可用；MySQL 8 服务（服务名 `MySQL80`）已运行。
- Spring Boot 3.x 官方支持 Java 17 基线，直接使用 JDK 27 构建存在注解处理器（Lombok）与字节码兼容风险。
- 处理方式：在项目根目录 `.tools/` 放置便携版 **JDK 17（Microsoft Build of OpenJDK）** 与 **Maven 3.10**，构建时通过 `JAVA_HOME`/`PATH` 临时指向，二者均**不修改系统环境变量**。若以后需要长期使用，可自行安装 JDK 17 并配置 `JAVA_HOME`。
- MySQL 客户端未被加入 PATH，可执行文件位于 `C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe`。
- 已用本机 MySQL `root` 账号创建 `campus` 库并导入 `schema.sql` / `data.sql`（17 张表、58 个菜单、示例数据）；连接信息已写入 `application.yml`。生产环境请改为环境变量注入，避免明文密码落盘。

---

## 3. 总体架构

```
┌──────────────────────────────┐        HTTP/JSON        ┌──────────────────────────────┐
│  Vue 3 SPA (localhost:5173)  │ ──────────────────────▶ │ Spring Boot API (:8080)      │
│  Element Plus + Pinia        │   /api/**  (Vite 代理)   │  Controller → Service → Mapper│
└──────────────────────────────┘                         └──────────────┬───────────────┘
                                                                        │ MyBatis-Plus
                                                              ┌─────────▼──────────┐
                                                              │  MySQL 8 (campus)  │
                                                              └────────────────────┘
```

- 前后端分离，统一 `/api` 前缀；开发期由 Vite 代理，生产期可由 Nginx 反向代理，避免跨域问题。
- 后端采用经典三层：`Controller`（协议与校验）→ `Service`（业务）→ `Mapper`（SQL）。VO 用于列表关联字段，避免前端多次请求。
- 认证：登录签发 JWT，前端存 `localStorage`，Axios 统一注入 `Authorization: Bearer <token>`；后端拦截器解析并写入 `AuthContext`。
- 数据访问：MyBatis-Plus 提供单表 CRUD 与分页；列表的关联字段通过自定义 SQL（JOIN + 分页）一次取回，**不做全量内存关联**。

---

## 4. 后端模块划分与目录结构

```
backend/
├─ pom.xml
└─ src/main/
   ├─ java/com/campus/
   │  ├─ CampusApplication.java
   │  ├─ common/                 # 统一响应、分页、异常
   │  │  ├─ R.java
   │  │  ├─ PageResult.java
   │  │  ├─ BizException.java
   │  │  └─ GlobalExceptionHandler.java
   │  ├─ config/                 # MyBatis-Plus、Web/CORS、拦截器注册
   │  ├─ security/               # JWT、登录上下文、权限注解
   │  ├─ auth/                   # 登录、当前用户、菜单
   │  ├─ system/                 # 用户、角色、菜单
   │  ├─ student/                # 学生、院系、专业、班级
   │  ├─ academic/               # 课程、开课、选课、成绩
   │  ├─ hr/                     # 教师档案
   │  ├─ dorm/                   # 宿舍
   │  ├─ finance/                # 学费账单
   │  └─ dashboard/              # 仪表盘统计
   └─ resources/
      ├─ application.yml         # MySQL 连接占位（默认）
      ├─ application-demo.yml    # H2 内存库，仅用于本地预览
      └─ db/
         ├─ schema.sql           # 建表（MySQL 8 / H2 兼容）
         └─ data.sql             # 初始化数据（账号、菜单、示例数据）
```

每个业务模块内部统一为：`entity` / `mapper` / `service` / `controller`（必要时加 `vo`、`dto`）。后续定制时可按模块独立演进，避免横向耦合。

### 4.1 统一响应
```json
{ "code": 0, "message": "ok", "data": {} }
```
- `code = 0` 成功；`401` 未登录/令牌失效；`403` 无权限；`400/500` 业务与系统异常。
- 分页数据统一为 `{ records, total, page, size }`。

---

## 5. 前端目录结构

```
frontend/
├─ vite.config.ts               # /api 代理到 8080
├─ src/
│  ├─ main.ts                   # 挂载 Vue / Pinia / Router / Element Plus
│  ├─ App.vue
│  ├─ api/                      # axios 实例与各模块接口封装
│  ├─ router/                   # 静态路由表 + 权限守卫
│  ├─ stores/                   # Pinia：auth（token/用户/权限/菜单）
│  ├─ layout/                   # 侧边栏 + 顶栏 + 内容区
│  ├─ components/
│  │  └─ CrudPage.vue           # 通用列表/搜索/分页/新增/编辑对话框
│  └─ views/
│     ├─ login/  dashboard/
│     ├─ system/ student/ academic/ hr/ dorm/ finance/
```

**为什么用通用 `CrudPage`**：多数模块是标准的“搜索 + 分页表格 + 新增/编辑弹窗”。将其抽象为配置驱动的组件，页面只声明列、表单字段和接口，重复代码少，后续加字段只改配置；对复杂页面（选课、成绩、菜单树）仍写独立页面，不被通用组件限制。

---

## 6. 数据库设计

数据库名：`campus`，字符集 `utf8mb4`。共 17 张表。

### 6.1 权限域
| 表 | 说明 | 关键字段 |
| --- | --- | --- |
| `sys_user` | 系统用户 | `username` 唯一、`password`(BCrypt)、`real_name`、`status` |
| `sys_role` | 角色 | `code` 唯一、`name` |
| `sys_menu` | 菜单/权限点 | `parent_id`、`type`(0目录/1菜单/2按钮)、`path`、`component`、`perms`、`sort`、`visible` |
| `sys_user_role` | 用户-角色 | `(user_id, role_id)` 唯一 |
| `sys_role_menu` | 角色-菜单 | `(role_id, menu_id)` 唯一 |

### 6.2 学生域
| 表 | 说明 | 关键字段 |
| --- | --- | --- |
| `org_dept` | 院系 | `code` 唯一、`name`、`dean` |
| `org_major` | 专业 | `dept_id`、`code` 唯一、`duration`（学制）、`degree` |
| `org_class` | 班级 | `major_id`、`name`、`grade_year`、`counselor` |
| `stu_student` | 学生档案 | `student_no` 唯一、`dept_id/major_id/class_id`、`enroll_year`、`status` |

### 6.3 教务域
| 表 | 说明 | 关键字段 |
| --- | --- | --- |
| `edu_course` | 课程库 | `code` 唯一、`credit`、`hours`、`course_type`、`dept_id` |
| `edu_offering` | 开课/教学班 | `course_id`、`teacher_id`、`semester`、`capacity`、`status` |
| `edu_enrollment` | 选课与成绩 | `student_id`、`offering_id`、`score`、`status`；`(student_id, offering_id)` 唯一 |

> 成绩不单独建表，直接落在 `edu_enrollment.score`，成绩页即“已选课程的分数维护”。若后续需要补考/重修多次成绩，再拆 `edu_grade` 表，不影响现有接口。

### 6.4 人事、宿舍、财务
| 表 | 说明 | 关键字段 |
| --- | --- | --- |
| `hr_teacher` | 教师档案 | `teacher_no` 唯一、`dept_id`、`title`、`hire_date` |
| `dorm_building` | 宿舍楼 | `code` 唯一、`name`、`gender`、`floors` |
| `dorm_room` | 房间 | `building_id`、`room_no`、`capacity`；`(building_id, room_no)` 唯一 |
| `dorm_assignment` | 住宿分配 | `student_id`、`room_id`、`bed_no`；`(room_id, bed_no)` 唯一 |
| `fin_bill` | 学费账单 | `student_id`、`semester`、`fee_type`、`amount`、`paid_amount`、`status` |

### 6.5 设计约定
- 所有表使用 `BIGINT AUTO_INCREMENT` 主键，统一 `create_time`（必要时加 `update_time`）。
- 示例骨架不建物理外键，仅建索引，便于后续数据迁移、分库与定制；一致性由 Service 校验保证。
- 逻辑删除未启用，删除为物理删除；若学校要求留痕，可统一加 `deleted` 字段并启用 MyBatis-Plus 逻辑删除。
- 枚举用 `TINYINT`/短字符串：状态 1 正常、0 停用；学生状态 1 在读、2 休学、3 毕业；账单状态 1 未缴、2 部分、3 已缴。

---

## 7. 主要接口清单

统一前缀 `/api`，除登录外均需 `Authorization: Bearer <token>`。

### 7.1 认证
| 方法 | 路径 | 说明 |
| --- | --- | --- |
| POST | `/api/auth/login` | 登录，返回 token、用户、角色、权限码、菜单树 |
| GET | `/api/auth/me` | 当前用户信息与菜单（刷新页面用） |
| POST | `/api/auth/logout` | 退出（前端清 token，后端无状态） |

### 7.2 系统
| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/api/system/users?page=&size=&keyword=` | 用户分页（含角色） |
| POST / PUT / DELETE | `/api/system/users`、`/{id}` | 新增 / 编辑 / 删除，编辑可重置密码、分配角色 |
| GET | `/api/system/roles` | 角色分页 |
| POST / PUT / DELETE | `/api/system/roles`、`/{id}` | 维护角色；PUT 可附 `menuIds` 分配权限 |
| GET | `/api/system/menus` | 菜单树（管理页） |
| POST / PUT / DELETE | `/api/system/menus`、`/{id}` | 菜单/权限点维护 |

### 7.3 学生与组织
| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET/POST/PUT/DELETE | `/api/students` | 学生分页（含院系/专业/班级名称）、增改删 |
| GET/POST/PUT/DELETE | `/api/org/depts` | 院系 |
| GET/POST/PUT/DELETE | `/api/org/majors?deptId=` | 专业 |
| GET/POST/PUT/DELETE | `/api/org/classes?majorId=` | 班级 |

### 7.4 教务
| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET/POST/PUT/DELETE | `/api/courses` | 课程库 |
| GET/POST/PUT/DELETE | `/api/offerings` | 开课（含课程名、教师名、已选人数） |
| GET/POST/DELETE | `/api/enrollments` | 选课列表 / 选课 / 退课（校验重复与容量） |
| PUT | `/api/enrollments/{id}/score` | 成绩录入 |

### 7.5 人事 / 宿舍 / 财务 / 仪表盘
| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET/POST/PUT/DELETE | `/api/teachers` | 教师档案（含院系名） |
| GET/POST/PUT/DELETE | `/api/dorm/buildings` | 宿舍楼 |
| GET/POST/PUT/DELETE | `/api/dorm/rooms` | 房间（含楼栋名、已住人数） |
| GET/POST/PUT/DELETE | `/api/dorm/assignments` | 住宿分配 |
| GET/POST/PUT/DELETE | `/api/finance/bills` | 学费账单（含学生信息） |
| GET | `/api/dashboard/stats` | 仪表盘汇总 |

---

## 8. 权限模型（RBAC）

```
用户 ──多对多── 角色 ──多对多── 菜单/权限点
                                  ├─ 目录（仅导航）
                                  ├─ 菜单（路由 + 列表权限码，如 student:student:list）
                                  └─ 按钮（操作权限码，如 student:student:add）
```

- 登录时按用户角色加载菜单与权限码，写入 JWT claims 并随登录响应返回。
- **前端**：路由 `meta.perm` 与本地权限码比对，无权限跳转首页；侧边栏由后端菜单树渲染；按钮可按权限码控制显隐（骨架中保留统一入口，后续细化）。
- **后端**：`AuthInterceptor` 校验 token；`@RequirePermission("xxx")` 标注在写操作上，拦截器校验权限码，`SUPER_ADMIN` 角色直接放行。前端隐藏按钮不能替代后端校验。
- 权限码命名：`模块:资源:动作`，例如 `system:user:add`、`academic:grade:edit`。
- 权限变更即时性：权限码随 token 下发，角色调整后需重新登录生效；如后续要求即时生效，可改为每次请求查缓存（Redis）。

---

## 9. 扩展性与性能约定（对应用户偏好）

1. **避免随数据规模线性增长的全局计算**
   - 列表一律分页（默认 10 条/页），不做“全表查出再内存过滤”。
   - 关联字段在 SQL 中 LEFT JOIN 一次取回，避免 N+1。
   - 统计接口（仪表盘）使用 `COUNT/SUM` 聚合，不拉全量数据到应用层。
   - 选课人数使用聚合子查询或计数，不在内存遍历全部选课记录。
2. **单页关联查询**
   - 学生列表、开课列表、选课列表、账单列表均使用定制 SQL + 分页插件，一条 SQL 完成列表与关联名称。
3. **增量与可扩展**
   - 表结构与接口围绕模块划分，新增字段只需改实体、SQL 与前端配置。
   - 状态、类型等枚举集中约定；后续可抽字典表 `sys_dict`。
   - 密码使用 BCrypt，接口返回不包含密码字段。
   - 数据库连接、JWT 密钥全部外置到 `application.yml`，便于按环境覆盖。
4. **改动现有逻辑前先给方案确认**：本骨架后续迭代遵循“先说明影响范围与方案，再改代码”。

---

## 10. 运行方式

### 10.1 真实 MySQL（推荐，本地已完成初始化）
1. 创建库：`CREATE DATABASE campus DEFAULT CHARACTER SET utf8mb4;`（本机已创建）
2. 执行 `backend/src/main/resources/db/schema.sql`、`db/data.sql`。（本机已导入）
3. 确认 `application.yml` 中 `spring.datasource.url/username/password`（本机已配置；其他环境替换，生产建议用环境变量）。
4. `mvn spring-boot:run` 启动后端，`npm run dev` 启动前端。

> 默认账号：`admin / admin123`（超级管理员）、`jwadmin / admin123`（教务）、`xgadmin / admin123`（学工）。首次登录后请修改密码。

### 10.2 本地预览（不连接 MySQL）
使用 `demo` profile 启动内存 H2（MySQL 兼容模式），自动执行同一套 `schema.sql` / `data.sql`，用于页面点通演示；真实环境仍以 MySQL 为准。

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=demo
```
