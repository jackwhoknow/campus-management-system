# 代码结构与代码设计说明

> 项目：综合性大学校园管理系统　版本：v0.1
> 适用范围：当前骨架代码的设计基线，以及后续前端实现、后端加固必须遵守的约定。
> 状态：**设计稿，待用户确认**。确认前不新增业务实现代码。

---

## 1. 总体分层与依赖方向

```
前端 SPA（Vue 3）
   │  HTTP /api（Vite 开发代理 → :8080）
   ▼
Controller（协议、参数校验、权限注解）
   ▼
Service（业务规则、事务、跨表校验）
   ▼
Mapper（MyBatis-Plus BaseMapper + 定制关联 SQL）
   ▼
MySQL 8（campus 库）

横切：common（响应/异常）、config（MP 分页、CORS、拦截器注册）、security（JWT、上下文、权限）
```

**依赖规则**
1. Controller 只依赖 Service，不直接写 SQL。
2. Service 依赖本模块 Mapper；允许为**只读展示**或**删除/容量校验**依赖其他模块 Mapper（如仪表盘聚合、课程删除前检查开课），但不允许反向依赖其他模块的 Service 形成环。
3. `common`、`config` 不依赖业务模块；`security` 不依赖业务模块，仅通过 `AuthContext` 暴露当前用户。
4. 跨模块关联只通过 ID 字段与只读查询完成，不做级联实体嵌套。

---

## 2. 后端包结构

```
backend/src/main/java/com/campus/
├─ CampusApplication.java
├─ common/                 R、PageResult、BizException、GlobalExceptionHandler
├─ config/                 MybatisPlusConfig、WebConfig
├─ security/               JwtUtil、AuthInterceptor、AuthContext、CurrentUser、RequirePermission
├─ auth/                   controller / service / dto / vo
├─ system/                 controller / service / mapper / entity / vo
├─ student/                controller / service / mapper / entity / vo
├─ academic/               controller / service / mapper / entity / dto / vo
├─ hr/                     controller / service / mapper / entity / vo
├─ dorm/                   controller / service / mapper / entity / vo
├─ finance/                controller / service / mapper / entity / vo
└─ dashboard/              controller / service / mapper / vo
```

每个业务模块统一分层：

| 层 | 职责 | 约定 |
| --- | --- | --- |
| `entity` | 表映射对象 | 与表一一对应，`@TableName`，字段驼峰；只放持久化字段 |
| `dto` | 入参对象 | 仅登录、选课、成绩录入等需要专门校验的接口使用，加 Jakarta Validation |
| `vo` | 出参对象 | 列表关联字段、下拉选项；不包含密码等敏感字段 |
| `mapper` | 数据访问 | 单表继承 `BaseMapper`；关联分页用 `@Select` + `<script>` |
| `service` | 业务 | 继承 `ServiceImpl` 复用 CRUD；多表写操作加 `@Transactional` |
| `controller` | 协议 | REST 路径、参数绑定、`@RequirePermission`；返回 `R<T>` |

> 当前 CRUD 写操作直接接收 `entity`（如 `SysUser`、`StuStudent`）；只有登录、选课、成绩使用 DTO。后续字段校验复杂化时，再逐步引入 `XxxSaveDTO`，不一次性重构。

---

## 3. 模块边界与依赖关系

| 模块 | 职责 | 依赖 |
| --- | --- | --- |
| auth | 登录、当前用户、菜单树 | system 的 Mapper、security、BCrypt |
| system | 用户 / 角色 / 菜单 / 权限分配 | 自身 |
| student | 学生档案、院系、专业、班级 | 自身；班级删除检查学生 |
| academic | 课程、开课、选课、成绩 | student / hr 的 ID；课程删除检查开课、开课删除检查选课 |
| hr | 教师档案 | 自身；院系下拉来自 student 模块的 `/org/depts/all` |
| dorm | 楼栋、房间、住宿分配 | student 的 ID；房间删除检查住宿 |
| finance | 学费账单 | student 的 ID |
| dashboard | 首页统计 | 只读依赖 student / hr / academic / dorm / finance 的 Mapper |

**边界说明**
- `dashboard` 为只读聚合模块，直接调用各模块 Mapper 是刻意设计；不把统计逻辑塞进各业务 Service，避免污染模块职责。
- 前端下拉选项跨模块调用（如开课页需要课程、教师选项），由 Controller 提供 `/options` 端点，不暴露全量列表。

---

## 4. 关键类与职责

| 类 | 职责 |
| --- | --- |
| `R<T>` | 统一响应 `{code,message,data}`；`code=0` 成功 |
| `PageResult<T>` | 分页响应 `{records,total,page,size}` |
| `BizException` | 业务异常，带 `code`，由全局处理器转成统一响应 |
| `GlobalExceptionHandler` | 业务异常、参数校验、唯一键冲突、未知异常统一兜底 |
| `MybatisPlusConfig` | 注册分页插件（单页最大 200 条）、BCrypt Bean |
| `WebConfig` | 注册 `AuthInterceptor`（`/api/**`，排除 `/api/v1/auth/login`）、开发期 CORS |
| `JwtUtil` | 签发/解析 JWT；claims 含 uid、username、realName、roles、perms |
| `AuthContext` | 请求级 `ThreadLocal<CurrentUser>`，请求结束清理 |
| `AuthInterceptor` | 校验 Bearer token、写入上下文、校验 `@RequirePermission` |
| `RequirePermission` | 方法/类级权限码注解；`SUPER_ADMIN` 自动放行 |
| `AuthService` | 登录校验、加载角色/权限/菜单、组装 `LoginVO` |
| `SysUserService` | 用户分页（页面内一次批量查角色）、新增/编辑/角色分配 |
| `SysRoleService` | 角色分页、菜单授权、被用户引用时禁止删除 |
| `SysMenuService` | 菜单树构建、菜单 CRUD、删除前检查子节点 |
| `StudentService` / `Org*Service` | 学生与组织 CRUD、删除前引用检查 |
| `EnrollmentService` | 选课（重复、容量、开放状态校验）与成绩录入 |
| `DashboardService` | 汇总卡片 + 院系人数 + 账单状态，全部走聚合 SQL |

---

## 5. 统一响应与异常处理

**成功**
```json
{ "code": 0, "message": "ok", "data": {} }
```

**失败约定**
- 业务异常（如“选课人数已满”）：HTTP 200 + `{"code":400,...}`，由前端统一拦截提示。
- 未登录 / token 失效：拦截器直接写 HTTP **401** + `{"code":401,...}`。
- 无权限：拦截器直接写 HTTP **403** + `{"code":403,...}`。
- 参数校验失败：`code=400`，message 带字段提示。
- 唯一键冲突：`code=400`，提示“数据已存在，请检查编号/名称等唯一字段”。
- 未知异常：`code=500`，日志记录堆栈，响应不暴露内部细节。

> 前端请求封装必须同时处理“HTTP 401/403”和“HTTP 200 但 body.code≠0”两种失败形态。

---

## 6. JWT 与权限拦截落点

```
登录 POST /api/v1/auth/login
  → 校验账号/密码/状态
  → 查询角色、权限码、菜单
  → JWT(uid, username, realName, roles, perms) + 菜单树返回

业务请求 /api/v1/**
  → AuthInterceptor 解析 Bearer token
  → CurrentUser 写入 AuthContext
  → 读取方法/类上的 @RequirePermission
  → SUPER_ADMIN 放行；否则 perms 必须包含权限码
  → 失败直接 401/403，不进入 Controller
```

- 权限码格式：`模块:资源:动作`，列表权限挂在菜单行，增删改挂在按钮行。
- 权限码随 token 下发，角色变更后需重新登录生效；后续若要求即时生效，可改为 Redis 缓存权限。
- 前端菜单来自后端菜单树；前端路由 `meta.perm` 与本地权限码比对，只做**展示层控制**，后端注解才是安全边界。

---

## 7. 分页与“单跳关联查询”的具体实现

**原则**
1. 所有列表接口必须分页，默认 10 条/页，单页最大 200 条。
2. 列表所需关联名称，通过**一条 LEFT JOIN SQL** 取回，禁止 N+1。
3. 只对“当前页”数据做二次装配（如用户角色），禁止全表加载。
4. 统计使用 `COUNT / SUM` 聚合，禁止把明细拉到应用层循环计算。
5. 下拉选项端点使用关键字 + `LIMIT`（20/30/50），不做全量下拉。

**实现方式**
- 分页：MyBatis-Plus `PaginationInnerInterceptor` + `IPage<T>`；自定义 SQL 第一个参数传 `Page<T>`。
- 关联分页示例：
  - 学生：`stu_student LEFT JOIN org_dept/org_major/org_class`
  - 开课：`edu_offering LEFT JOIN edu_course/hr_teacher`，已选人数用相关子查询 `COUNT`。
  - 选课：`edu_enrollment LEFT JOIN stu_student/edu_offering/edu_course/hr_teacher`。
  - 账单：`fin_bill LEFT JOIN stu_student/org_class`。
- 用户角色：先分页查用户，再用当前页用户 ID 集合**一次**查 `sys_user_role`，在内存中按用户分组（只处理当前页数据）。
- 仪表盘：`GROUP BY` 院系统计、账单状态统计、`SUM(amount-paid_amount)`，均为数据库聚合。

> 关联名称优先用 JOIN 取“当前值”。若后续引入开课/选课/账单快照冗余，必须遵循第 12.3 节的单写源与刷新规则，禁止主数据与交易表双向多处写。

---

## 8. 命名与编码规范

- **数据库**：表名小写下划线（`sys_user`、`edu_enrollment`），主键 `id BIGINT AUTO_INCREMENT`，时间字段 `create_time`，金额 `DECIMAL`，状态 `TINYINT`。
- **Java**：类名大驼峰，方法/字段小驼峰；实体与表对应（`EduOffering` → `edu_offering`）；VO 以 `VO` 结尾，DTO 以 `Request` 结尾。
- **REST**：资源复数、全小写；分页 `GET /api/v1/{resources}`，新增 `POST`，修改 `PUT /{id}`，删除 `DELETE /{id}`；子资源用 `/api/v1/{module}/{resources}`。
- **权限码**：`system:user:add`、`academic:grade:edit`，新增资源必须同步菜单/按钮数据。
- **枚举**：状态 1 启用/正常，0 停用；学生 1 在读、2 休学、3 毕业；账单 1 未缴、2 部分、3 已缴。
- **事务**：涉及多表写入（用户+角色、角色+菜单、选课校验+写入）加 `@Transactional`。
- **注释与提示**：业务提示用中文；复杂 SQL 或非直观逻辑写简短注释；不写无意义注释。

---

## 9. 前端目录结构与约定（设计稿，尚未实现）

```
frontend/src/
├─ api/
│  ├─ http.ts              axios 实例、token 注入、code/401/403 统一处理
│  └─ index.ts             按模块分组的接口函数（auth/system/student/...）
├─ router/index.ts         静态路由表 + 全局守卫
├─ stores/auth.ts          token、用户、角色、权限、菜单
├─ layout/
│  ├─ index.vue            侧边栏 + 顶栏 + 内容区
│  └─ SidebarItem.vue      递归渲染后端菜单树
├─ components/
│  └─ CrudPage.vue         配置驱动的列表/搜索/分页/新增/编辑通用组件
├─ views/
│  ├─ login/index.vue
│  ├─ dashboard/index.vue
│  ├─ system/{UserList,RoleList,MenuList}.vue
│  ├─ student/{StudentList,OrgStructure}.vue
│  ├─ academic/{CourseList,OfferingList,EnrollmentList,GradeList}.vue
│  ├─ hr/TeacherList.vue
│  ├─ dorm/DormManage.vue
│  └─ finance/BillList.vue
└─ styles/index.css        布局与页面通用样式
```

**路由与权限映射**
- 当前采用**静态路由表**，`meta.perm` 与后端菜单 `perms` 保持一致；侧边栏由后端返回的菜单树渲染。
- 守卫：无 token → `/login`；有 token 但未加载用户 → `/auth/me`；`meta.perm` 不满足 → `/dashboard`。
- 新增页面必须同时：后端 `sys_menu` 增加菜单/权限点 → 前端路由增加条目 → 页面按钮使用权限码。

**请求封装**
- `baseURL='/api'`，Vite 代理到 `http://localhost:8080`。
- 请求头注入 `Authorization: Bearer <token>`。
- 响应：`body.code===0` 返回 `body.data`；401 清 token 跳登录；其他错误统一 `ElMessage` 提示。

**状态管理**
- Pinia `auth` store：`token`、`user`、`roles`、`perms`、`menus`、`loaded`。
- token 存 `localStorage`；刷新页面时用 `/auth/me` 恢复用户与菜单。
- 权限判断：`hasPerm(code)`，`SUPER_ADMIN` 或权限码命中即通过。

**通用列表组件契约**
- props：`api`、`title`、`columns`、`fields`、`search`、`defaults`、`perms`。
- `fields` 支持 input/number/select/date/textarea/switch、静态 options、远程 options；跨级联（学生院系→专业→班级）用独立页面实现，不强塞进通用组件。

---

## 10. 现有代码与设计的符合度审计

### 10.1 已符合设计
- 后端按模块分包、Controller/Service/Mapper/Entity/VO 分层清晰。
- 统一响应、全局异常、参数校验、唯一键冲突处理已落地。
- JWT 无状态认证、拦截器、注解权限、超级管理员放行已落地，并实测 403。
- 列表全部分页；学生/开课/选课/账单/教师/房间均使用单条 JOIN SQL；用户角色按当前页批量装配。
- 仪表盘统计全部使用聚合 SQL，无全量加载。
- BCrypt 密码存储，响应中不返回密码字段。

### 10.2 需要调整或补齐
| 项 | 现状 | 调整建议 | 优先级 |
| --- | --- | --- | --- |
| 前端工程完整性 | 仅有 `main.ts`、`App.vue` 与配置文件；`main.ts` 引用的 `router`、`styles` 尚不存在，`npm run dev/build` 目前会失败 | 先完成前端基础设施（路由、请求封装、store、布局、样式、登录页），再逐页实现 | 高（阻塞所有页面） |
| 数据库密码 | 明文写在 `application.yml` | 改为环境变量/本地未跟踪配置；生产禁用默认值 | 高 |
| 删除引用检查 | 教师删除未检查开课引用；学生删除未检查选课/住宿/账单 | 删除前增加引用计数检查，或改为逻辑删除 | 中 |
| 局部更新语义 | 多数 `PUT` 使用 `updateById`，未传字段会置空 | 约定前端提交完整表单；或改为显式字段更新/DTO | 中 |
| 宿舍调整 | 修改住宿记录未重新校验目标房间容量 | 更新时排除自身后重新计算容量 | 中 |
| 选课容量并发 | “查人数→插入”存在并发超卖窗口 | 后续用行锁/乐观更新或容量占用字段 | 中 |
| JWT 密钥 | 默认密钥写在配置中 | 生产替换为随机长密钥，走环境变量 | 高（生产） |
| CORS | 开发期允许所有来源 | 生产收敛到实际域名 | 中 |
| 选项端点上限 | LIMIT 硬编码 20/30/50 | 抽为常量/配置，按规模调整 | 低 |
| 测试 | 无自动化测试 | 补充接口冒烟测试与关键业务单测 | 中 |
| 审计字段 | 仅 `create_time`，无 `update_time`、操作人 | 真实学校定制时补审计字段与操作日志 | 低 |
| 逻辑删除 | 物理删除 | 若有留痕要求，统一加 `deleted` 并启用 MP 逻辑删除 | 低 |
| H2 demo | `application-demo.yml` 已存在，且有 H2 依赖与 `cnt` 别名兼容处理 | 保留，仅用于冒烟；真实路径走 MySQL | 已锁定 |

---

## 11. 面向真实学校定制的扩展点

1. 新增业务模块：按 `模块/controller-service-mapper-entity-vo` 复制，菜单与权限点入库即可接入。
2. 字段扩展：定制字段走 `sys_entity_ext` 扩展表或规则配置 JSON，不给业务主表加列；主表字段只增不删，旧字段标记废弃。详见第 12 节。
3. 组织架构深化：若院系/专业/班级层级变化，仅影响 student 模块与相关下拉端点。
4. 成绩模型：若拆出 `edu_grade`（补考/重修），只影响 academic 模块与成绩页，选课接口保持不变。
5. 权限细化：如改数据权限（院系隔离），在 Service 层统一注入数据范围条件，不改 Controller。
6. 部署：前端静态资源 + Nginx 反代 `/api`（若启用 v1 则为 `/api/v1`），后端无状态可水平扩展；JWT 密钥与数据库连接全部外置。

---

## 12. 稳定性、冗余与兼容性落地约束

> 本节是设计约束，不要求现在改表或改代码；与现有实现冲突的项见 architecture.md 第 10.7 节。

### 12.1 分层与写入口

1. L1 核心主数据（院系/专业/班级/学生/教师/课程）只允许所属模块 Service 写入；其他模块只能通过 Mapper 做只读查询。
2. L3 交易数据（开课/选课/住宿/账单）由所属模块 Service 在事务内写入；跨模块校验只读，不反向调用其他 Service。
3. 易变规则（选课限制、成绩计算、审批、宿舍分配、收费）不得硬编码在 Service；后续统一从 `sys_rule` 读取，按作用域与生效区间取版本。
4. 删除主数据前必须检查引用；引用检查放在 Service，不依赖数据库外键。

### 12.2 扩展字段

- 统一通过 `sys_entity_ext` 读写：`entity_type + entity_id + field_key` 唯一定位；`value_type` 决定校验与反序列化。
- 字段定义放 `sys_ext_field`（label、type、required、options、status），Service 先校验定义再写值。
- 禁止用 `field_key` 拼接 SQL；查询扩展字段必须参数化，并对 `(entity_type, field_key)` 建索引。
- 扩展字段不参与核心列表排序/过滤；确需过滤时，建专用索引表或物化列，不在 EAV 表上全表扫描。
- 主表字段只增不删：新增列 → 回填 → 旧字段标记 `@Deprecated`/文档废弃；至少跨一个发布周期再评估移除；禁止原地改语义/类型。
- JSON 列只用于规则配置或非索引元数据，不用于核心业务字段。

### 12.3 冗余与快照

- 每个冗余字段只有一个写入源；禁止课程 Service 与开课 Service 同时写 `course_name` 这类双向写。
- 快照字段命名带 `_snapshot` 语义（DTO/VO 与文档明确标注），与实时 JOIN 字段区分。
- 开课、选课、账单允许保存“当时名称/学分/金额”快照；学生院系/专业/班级名称默认不存，列表用 JOIN 取当前值。
- 快照只在创建/生成时写入，不随主数据改名自动刷新；如需同步当前名称，走显式管理操作并留审计。
- 学生名称类“当前展示冗余”若启用，由学生 Service 单写，组织改名后异步刷新，允许 ≤5 分钟不一致。
- 计数类冗余（如 `selected_count`）由选课 Service 在同一事务内增减；不存计数时一律用聚合查询。
- 权限、状态、金额计算、唯一键、ID 不允许冗余。

### 12.4 健壮性

- **审计**：核心表具备 `create_time/update_time/create_by/update_by`；用 MyBatis-Plus `MetaObjectHandler` 统一填充，禁止各 Service 手写。
- **软删除**：核心主数据具备 `deleted` 与 `@TableLogic`；关系表与选课/住宿交易表保持物理删除；删除前仍做引用检查。
- **乐观锁**：交易表与易并发编辑表加 `version` 与 `@Version`；更新失败返回“数据已被修改，请刷新”。
- **唯一约束**：业务编码、学号/工号、关系组合键、选课组合键必须唯一；Service 捕获唯一键异常并转稳定业务错误。
- **幂等**：新增/选课/缴费支持 `Idempotency-Key`；无键时用自然唯一键（如 `student_id + offering_id`）兜底，重复请求返回同一结果。
- **引用检查**：按 architecture.md 10.4 的矩阵逐项实现；被引用时拒绝删除或转逻辑删除。
- **无物理外键**：写入前校验父记录存在；定期巡检孤立行；巡检只告警，不自动级联删除。
- **并发**：选课容量用条件更新或行锁；编辑用乐观锁；事务内不做远程调用/长耗时操作。
- **一致性巡检**：定时检查孤立行、计数与明细、当前展示型冗余漂移；历史快照不自动修复。

### 12.5 接口兼容

- 已统一前缀 `/api/v1`；旧 `/api` 不再提供。破坏性变更只能进入 v2。
- v1 内只增不改：新增可选字段/端点/枚举值；不重命名、不删除、不改类型与含义。
- 字段废弃：文档/OpenAPI 标记 deprecated，至少保留一个发布周期（建议 90 天）；前端忽略未知字段。
- 错误码：`0` 成功；建议稳定码段（1xxx 认证、2xxx 参数、3xxx 权限、4xxx 业务、5xxx 系统）；已发布码不复用。当前 400/401/403/500 需在 v1 冻结前统一映射。
- 分页/响应结构 `{code,message,data}`、`{records,total,page,size}` 不在 v1 内改形。
- 破坏性变更只能进 v2；v1 与 v2 并行期至少覆盖一个迁移周期。

### 12.6 多学校

- v1 不引入 `school_id`，按单学校运行；不写死“学校只有一所”的业务常量。
- 当前学校上下文后续统一从租户/`AuthContext` 获取；主键保持全局唯一，避免未来加租户时重建主键。
- 若确认多学校，必须一次性加 `sys_school`、所有业务表 `school_id`、`(school_id, ...)` 组合唯一键、租户拦截器与种子数据；不做零散加列。

### 12.7 待确认项

与 architecture.md 10.7 一致，未决项包括：软删除字段范围、扩展/规则表建设时点、快照冗余字段范围、教学班/账单组合唯一键、幂等键、`school_id`（已定暂不引入）。审计、version、`/api/v1` 已完成迁移。

