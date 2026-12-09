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
- 所有表使用 `BIGINT AUTO_INCREMENT` 主键，统一 `create_time/update_time/create_by/update_by`，并带 `version` 乐观锁字段。
- 示例骨架不建物理外键，仅建索引，便于后续数据迁移、分库与定制；一致性由 Service 校验保证。
- 核心主数据/资源表已启用逻辑删除（`deleted`，13 张表）；关系表与选课/住宿交易表保持物理删除，避免组合唯一键阻断重新选课/分配。
- 枚举用 `TINYINT`/短字符串：状态 1 正常、0 停用；学生状态 1 在读、2 休学、3 毕业；账单状态 1 未缴、2 部分、3 已缴。

> 以上为当前实现约定。面向后续定制的稳定性分层、扩展字段、冗余、健壮性与接口兼容约束见第 10 节；两者冲突时以第 10 节为设计目标，并列入 10.7 待确认项，不直接改表。

---

## 7. 主要接口清单

统一前缀当前为 `/api`，除登录外均需 `Authorization: Bearer <token>`。

> 接口已统一迁移到 `/api/v1`；旧 `/api` 不再提供。T1 收口后，契约变更仍只能由 T1 修改。

### 7.1 认证
| 方法 | 路径 | 说明 |
| --- | --- | --- |
| POST | `/api/v1/auth/login` | 登录，返回 token、用户、角色、权限码、菜单树 |
| GET | `/api/v1/auth/me` | 当前用户信息与菜单（刷新页面用） |
| POST | `/api/v1/auth/logout` | 退出（前端清 token，后端无状态） |

### 7.2 系统
| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/api/v1/system/users?page=&size=&keyword=` | 用户分页（含角色） |
| POST / PUT / DELETE | `/api/v1/system/users`、`/{id}` | 新增 / 编辑 / 删除，编辑可重置密码、分配角色 |
| GET | `/api/v1/system/roles` | 角色分页 |
| POST / PUT / DELETE | `/api/v1/system/roles`、`/{id}` | 维护角色；PUT 可附 `menuIds` 分配权限 |
| GET | `/api/v1/system/menus` | 菜单树（管理页） |
| POST / PUT / DELETE | `/api/v1/system/menus`、`/{id}` | 菜单/权限点维护 |

### 7.3 学生与组织
| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET/POST/PUT/DELETE | `/api/v1/students` | 学生分页（含院系/专业/班级名称）、增改删 |
| GET/POST/PUT/DELETE | `/api/v1/org/depts` | 院系 |
| GET/POST/PUT/DELETE | `/api/v1/org/majors?deptId=` | 专业 |
| GET/POST/PUT/DELETE | `/api/v1/org/classes?majorId=` | 班级 |

### 7.4 教务
| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET/POST/PUT/DELETE | `/api/v1/courses` | 课程库 |
| GET/POST/PUT/DELETE | `/api/v1/offerings` | 开课（含课程名、教师名、已选人数） |
| GET/POST/DELETE | `/api/v1/enrollments` | 选课列表 / 选课 / 退课（校验重复与容量） |
| PUT | `/api/v1/enrollments/{id}/score` | 成绩录入 |

### 7.5 人事 / 宿舍 / 财务 / 仪表盘
| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET/POST/PUT/DELETE | `/api/v1/teachers` | 教师档案（含院系名） |
| GET/POST/PUT/DELETE | `/api/v1/dorm/buildings` | 宿舍楼 |
| GET/POST/PUT/DELETE | `/api/v1/dorm/rooms` | 房间（含楼栋名、已住人数） |
| GET/POST/PUT/DELETE | `/api/v1/dorm/assignments` | 住宿分配 |
| GET/POST/PUT/DELETE | `/api/v1/finance/bills` | 学费账单（含学生信息） |
| GET | `/api/v1/dashboard/stats` | 仪表盘汇总 |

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
   - 表结构与接口围绕模块划分；核心字段新增走迁移脚本，定制字段走扩展表，不给业务主表随意加列（见第 10 节）。
   - 状态、类型等枚举集中约定；后续可抽字典表 `sys_dict`。
   - 密码使用 BCrypt，接口返回不包含密码字段。
   - 数据库连接、JWT 密钥全部外置到 `application.yml`，便于按环境覆盖。
4. **改动现有逻辑前先给方案确认**：本骨架后续迭代遵循“先说明影响范围与方案，再改代码”。

---

## 10. 稳定性、冗余与演进设计约束

> 本节是**设计约束**，用于第一版交付后的持续修改；不要求现在改表或改代码。与现有 schema 的差异统一列在 10.7。

### 10.1 稳定性分层

| 层级 | 表 | 变更频率 | 约束 |
| --- | --- | --- | --- |
| L1 核心主数据 | `org_dept`、`org_major`、`org_class`、`stu_student`、`hr_teacher`、`edu_course`、`sys_user`、`sys_role`、`sys_menu` | 低 | 规范化、少变；编码/名称唯一；结构变更走迁移与影响评审；不随学校定制随意加列 |
| L2 资源与规则 | `dorm_building`、`dorm_room`；规划中的 `sys_rule`、`sys_config`、`sys_ext_field` | 中 | 资源数据可维护；易变规则放配置/规则表，改数据不改代码 |
| L3 业务交易 | `edu_offering`、`edu_enrollment`、`dorm_assignment`、`fin_bill` | 高 | 追加/更新为主；保留历史；需要审计、版本与幂等 |
| L4 关系表 | `sys_user_role`、`sys_role_menu` | 中 | 事务内整体替换；唯一约束防重复 |
| L5 派生数据 | 仪表盘统计 | 只读 | 聚合计算，不持久化；不参与业务判断 |

**分层规则**
1. L1 只做规范化主数据；院系/专业/班级、学生、教师、课程的结构调整必须走迁移脚本与影响清单。
2. L2 的“规则”与“资源”分离：规则用配置表 + 版本 + 生效区间，管理员改数据即可，不发版。
3. L3 以追加和状态流转为主；纠错保留原记录或审计轨迹，不直接覆盖历史。
4. L4 由 Service 在事务内先删后插，避免部分授权。
5. L5 只读聚合，不写回业务表。

**易变规则下沉清单**

| 规则 | 当前实现 | 目标载体 | 变更方式 |
| --- | --- | --- | --- |
| 选课开关、学分上限、跨院系限制、容量覆盖 | 硬编码在 academic Service | `sys_rule`（`rule_type=ENROLLMENT`，按学期/专业作用域） | 管理员配置，带版本与生效区间 |
| 成绩及格线、GPA/绩点映射、舍入规则 | 硬编码/未实现 | `sys_rule`（`rule_type=GRADE`） | 配置化，成绩计算读取规则快照 |
| 审批流 | 未实现 | `flow_definition` / `flow_instance`（后续） | 流程配置，不写死在业务代码 |
| 宿舍分配策略（性别/年级/专业优先级） | 硬编码校验 | `sys_rule`（`rule_type=DORM_ASSIGN`） | 配置权重与优先级 |
| 收费/减免规则 | 硬编码 | `sys_rule`（`rule_type=FINANCE`） | 配置费率与减免条件 |

建议 `sys_rule` 字段：`id`、`rule_type`、`rule_key`、`scope_type`（全局/学期/院系/专业）、`scope_id`、`config_json`、`version`、`effective_from`、`effective_to`、`status`、`create_time`、`update_time`；唯一约束建议 `(rule_type, rule_key, scope_type, scope_id, version)`。配置变更保留版本，业务读取时按当前时间与作用域取生效版本。

> 上述 `sys_rule` 等表目前不存在，属于后续增强；当前不改表。

### 10.2 扩展机制

**首选：扩展表，而不是给主表加列**

建议表 `sys_entity_ext`：

| 字段 | 说明 |
| --- | --- |
| `id` | 主键 |
| `entity_type` | 实体类型，如 `student`、`teacher`、`course` |
| `entity_id` | 主表主键 |
| `field_key` | 扩展字段键 |
| `value_type` | `string/number/date/bool/json` |
| `field_value` | 文本或 JSON 值 |
| `create_time` / `update_time` | 审计时间 |
| 唯一约束 | `(entity_type, entity_id, field_key)` |
| 索引 | `(entity_type, field_key)` |

可选字段注册表 `sys_ext_field`：`entity_type`、`field_key`、`label`、`value_type`、`required`、`options_json`、`status`，用于校验和前端动态表单。

**规则**
1. 定制字段优先走扩展表；**不给业务主表加定制列**。
2. JSON 列只用于规则配置或不需要索引的元数据（如 `sys_rule.config_json`），不用于核心查询字段。
3. 扩展字段需要筛选/排序时，单独建索引表或物化列，不在 EAV 表上做全表扫描。
4. 主表字段**只增不删**：新增字段先加列并回填；旧字段保留并标记废弃（文档、实体 `@Deprecated`、迁移注释），至少跨一个发布周期后再评估移除。
5. 不允许原地改字段语义或类型；需要变更时新增字段并迁移，旧字段进入废弃期。
6. 扩展字段读写必须经 Service 校验字段注册表，禁止用字段键拼接 SQL。

### 10.3 冗余策略

**原则**
- 冗余只用于**展示或历史留痕**，不用于权限、容量、状态、金额计算等业务判断。
- 每个冗余字段只有一个写入源；**禁止双向多处写**。
- 快照字段命名带 `_snapshot` 语义，避免与实时 JOIN 字段混淆。
- 主数据改名不级联改历史交易；需要“当前名称”时用 JOIN，需要“当时名称”时用快照。

| 冗余字段 | 是否允许 | 唯一写入源 | 刷新时机 | 允许不一致窗口 | 语义 |
| --- | --- | --- | --- | --- | --- |
| `stu_student.dept_name/major_name/class_name` | 可选，默认不存 | 学生 Service 在新增/编辑时写入 | 组织改名后异步刷新 | ≤ 5 分钟 | 当前展示；优先 JOIN，存则仅作展示缓存 |
| `edu_offering.course_code/course_name/credit/teacher_name` | 允许 | 开课 Service 创建时写入 | 不随课程/教师改名自动刷新；仅管理员显式同步 | 永久（历史快照） | 教学班当时信息；成绩单/历史展示 |
| `edu_enrollment.course_code/course_name/credit` | 允许 | 选课 Service 选课时写入 | 不刷新 | 永久（历史快照） | 成绩单历史，不随课程库变化 |
| `fin_bill.student_name/fee_type_name` | 允许 | 财务 Service 生成账单时写入 | 不自动刷新；更正走新账单/审计 | 永久（财务凭证） | 账单出具时信息 |
| `edu_offering.selected_count` | 可选 | 选课 Service 在事务内增减 | 与选课同事务 | 0 | 容量快速判断；不用时改用聚合查询 |
| 权限、状态、金额、ID、唯一键 | 禁止冗余 | 各自唯一主表 | — | 0 | 业务判断只能读唯一源 |

**当前实现**：上述名称字段均未冗余，列表通过一条 LEFT JOIN 取当前名称；这是 v1 的默认策略。是否增加快照字段列入 10.7 待确认。

### 10.4 健壮性清单

| 项 | 设计约束 | 当前状态 |
| --- | --- | --- |
| 审计字段 | 核心表具备 `create_time/update_time/create_by/update_by`；交易表保留操作来源 | 已通过 V20261209_01 迁移补齐 17 张表 |
| 软删除 | 核心主数据用 `deleted/deleted_at/deleted_by`；关系表可物理删除 | `deleted` 已加到 13 张核心/资源表；关系与选课/住宿交易表仍物理删除 |
| 乐观锁 | L3 交易表与易并发编辑的核心表加 `version`，MyBatis-Plus `@Version` | 17 张表已加 `version`，拦截器已启用 |
| 唯一约束 | 业务编码、学号/工号、关系表组合键、选课组合键必须唯一 | 已覆盖用户名、角色码、院系/专业/课程编码、学号、工号、选课、房间/床位等；教学班与账单组合键待补 |
| 幂等键 | 新增/选课/缴费等 POST 支持 `Idempotency-Key` 或自然唯一键；重复请求返回同一结果 | 选课有自然唯一键；账单/缴费幂等表待补 |
| 删除前引用检查 | 被引用主数据禁止物理删除或转逻辑删除 | 仅部分实现：班级→学生、课程→开课、开课→选课、房间→住宿；其余待补 |
| 无物理外键 | 应用层写入校验 + 定期一致性巡检；不依赖数据库 FK | 已不建物理外键；巡检未实现 |
| 并发控制 | 选课容量用行锁/条件更新；编辑用乐观锁；事务边界清晰 | 选课存在“查人数→插入”窗口，B1.4 处理 |
| 审计日志 | 关键写操作记录操作人、时间、前后值（后续 `sys_oper_log`） | 未实现；后续增强 |

**删除引用检查矩阵（目标）**

| 被引用对象 | 引用方 |
| --- | --- |
| `org_dept` | `org_major`、`stu_student`、`hr_teacher`、`edu_course` |
| `org_major` | `org_class`、`stu_student` |
| `org_class` | `stu_student` |
| `stu_student` | `edu_enrollment`、`dorm_assignment`、`fin_bill` |
| `hr_teacher` | `edu_offering` |
| `edu_course` | `edu_offering` |
| `edu_offering` | `edu_enrollment` |
| `dorm_building` | `dorm_room` |
| `dorm_room` | `dorm_assignment` |
| `sys_user` | `sys_user_role` |
| `sys_role` | `sys_user_role`、`sys_role_menu` |
| `sys_menu` | `sys_role_menu` |

**无物理外键下的巡检**
- 每日/每周用 `LEFT JOIN ... WHERE 父表.id IS NULL` 或 `NOT EXISTS` 检查孤立行，范围覆盖上表。
- 检查“计数/汇总”与明细一致（如启用 `selected_count` 时对比有效选课数；账单 `paid_amount` 与缴费明细）。
- 检查“当前展示型冗余”与主数据漂移；历史快照不参与自动修复。
- 发现问题只告警并生成修复清单，人工确认后修复；禁止自动级联删除。

### 10.5 接口兼容

1. **版本前缀**：已统一为 `/api/v1/...`；旧 `/api/...` 不再提供。后续破坏性变更只能进入 v2。
2. **只增不改**：v1 内不重命名/删除字段、不改字段类型与含义；新增字段必须可选并有默认值。
3. **字段废弃**：文档与 OpenAPI 标记 deprecated，响应保留至少一个发布周期（建议 90 天）；客户端必须容忍未知字段。
4. **错误码稳定**：`0` 成功；建议按域分配稳定码段（1xxx 认证、2xxx 参数、3xxx 权限、4xxx 业务、5xxx 系统），已发布的码不复用；当前 400/401/403/500 的映射需在 v1 冻结前统一。
5. **分页与响应结构稳定**：`{code,message,data}` 与 `{records,total,page,size}` 不在 v1 内改形；新增信息放可选字段。
6. **破坏性变更**：只能进入 v2；v1 与 v2 可并行一段时间，旧版至少保留一个迁移周期。

### 10.6 多学校预留

| 方案 | 优点 | 缺点 |
| --- | --- | --- |
| A. 现在就加 `school_id` | 一步到位，后续多校区无需大迁移 | 所有查询/唯一键/权限/种子数据都要带租户；示例项目复杂度和回归成本显著上升 |
| B. 只在少量根表预留 | 改动小，保留扩展点 | 后续仍要全表回填与唯一键重建，容易半途而废 |
| C. v1 不做，设计上预留（推荐） | 保持单学校简单；不阻塞当前交付 | 未来多学校需要一次集中迁移 |

**结论：v1 不引入 `school_id`。**
- 当前所有业务表无 `school_id`，按单学校运行。
- 为未来预留：主键继续全局唯一；不在业务代码写死“单学校”常量；当前学校上下文统一从 `AuthContext` 获取（后续可扩展为租户上下文）；组织根节点保持可替换。
- 若在 v1 冻结前明确多学校需求，必须一次性完成：`sys_school`、所有业务表 `school_id`、组合唯一键 `(school_id, ...)`、租户拦截器、种子数据与回归；不做零散加列。

### 10.7 与现有 schema 的差异与待确认项

| 项 | 现状 | 目标约束 | 状态 |
| --- | --- | --- | --- |
| API 前缀 | `/api/v1` | 保持 v1；破坏性变更才进 v2 | 已完成迁移 |
| 审计字段 | 17 张表已有 `create_time/update_time/create_by/update_by` | 保持 | 已完成 |
| 软删除 | 13 张核心/资源表已加 `deleted` | 核心主数据逻辑删除；交易/关系表物理删除 | 已完成迁移 |
| 乐观锁 | 17 张表已有 `version` | L3 交易表加 `version` | 已完成 |
| 扩展表 | 无 | `sys_entity_ext` / `sys_ext_field` | 后续增强，未建表 |
| 规则表 | 无，规则硬编码 | `sys_rule` / 流程表 | 后续增强，未建表 |
| 冗余快照 | 无；列表 JOIN 当前名称 | 开课/选课/账单可按需加快照 | 待确认字段范围 |
| 唯一约束 | 部分组合键缺失 | 教学班、账单等补组合唯一键 | 待确认 |
| 幂等键 | 仅选课自然唯一键 | 新增/缴费支持幂等键 | 待确认 |
| 多学校 | 无 `school_id` | v1 不引入，保留扩展点 | 已定：暂不引入 |
| 物理外键 | 未建 | 保持不建，应用层校验 + 巡检 | 已定：保持 |

> 以上均为设计约束；本轮**不修改 schema、不改代码**。确认后再排入 B1 或后续迭代。

---

## 11. 运行方式

### 11.1 真实 MySQL（推荐，本地已完成初始化）
1. 创建库：`CREATE DATABASE campus DEFAULT CHARACTER SET utf8mb4;`（本机已创建）
2. 执行 `backend/src/main/resources/db/schema.sql`、`db/data.sql`。（本机已导入）
3. 确认 `application.yml` 中 `spring.datasource.url/username/password`（本机已配置；其他环境替换，生产建议用环境变量）。
4. `mvn spring-boot:run` 启动后端，`npm run dev` 启动前端。

> 默认账号：`admin / admin123`（超级管理员）、`jwadmin / admin123`（教务）、`xgadmin / admin123`（学工）。首次登录后请修改密码。

### 11.2 本地预览（不连接 MySQL）
使用 `demo` profile 启动内存 H2（MySQL 兼容模式），自动执行同一套 `schema.sql` / `data.sql`，用于页面点通演示；真实环境仍以 MySQL 为准。

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=demo
```
