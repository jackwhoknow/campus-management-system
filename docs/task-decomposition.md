# 任务拆分与 Agent 任务卡指南

> 项目：综合性大学校园管理系统
> 用途：指导如何把工作拆成**可独立执行、可机器验收**的 Agent 任务卡。
> 配套文档：[architecture.md](./architecture.md)、[code-design.md](./code-design.md)、[environment-setup.md](./environment-setup.md)
> Git 分支、波次机器数、人力配置不在本文展开，见 [task-breakdown.md](./task-breakdown.md) 第 11–13 节。
> 状态：设计文档；不包含业务实现代码。
> 顶层执行模型：T1–T5 五个任务；C1–C10、B1 仅作为 T2/T3 内部的批次标识。

---

## 0. 五个顶层任务（主结构）

| 顶层任务 | 目标 | 主要产出 | 完成门槛 |
| --- | --- | --- | --- |
| **T1 总体架构** | 冻结架构、代码设计、前后端接口契约、数据库 schema | `architecture.md`、`code-design.md`、`api-contract.md`、`schema.sql`、迁移/回滚脚本 | 契约与 schema 评审通过；`/api/v1` 与审计/软删除/version 约束落地；T1 是契约唯一来源 |
| **T2 前端代码** | 按批次实现前端基础设施与业务页面 | 前端代码、页面、请求封装 | 每批构建通过，并立即通过 T4 评审与 T5 冒烟 |
| **T3 后端代码** | 按批次实现认证、系统、学生、教务、人事、宿舍、财务 | 后端代码、接口、Mapper、测试支撑 | 每批构建通过，并立即通过 T4 评审与 T5 冒烟 |
| **T4 Code Review** | 对每个 T2/T3 批次独立评审 | 评审记录、问题清单、合入结论 | 每批一次，不得堆积到最后；S1/S2 清零 |
| **T5 代码测试** | 每批冒烟 + 前后端联调验收 | 测试记录、缺陷、验收结论 | 每批一次；最终全量联调通过 |

**批次映射**
- T2 批次：`C1`（前端基础设施）、`C2`、`C3`、`C4`、`C5`、`C6`、`C7`、`C8`、`C9`。
- T3 批次：`B1`（后端加固）、认证/系统、学生与组织、教务、人事、宿舍、财务。
- T4/T5 对每个 T2/T3 批次各执行一次；批次完成定义见 4.1 与 5.4。

**硬规则**
1. 契约（接口字段、错误码、schema）只能由 T1 修改；T2/T3 发现接口不够用，只能提交变更请求并记录，不得自行加字段或改返回结构。
2. T2/T3 必须按模块分批交付；每批交付后立即进入 T4 和 T5，不允许全部写完再集中评审/测试。
3. 每批必须产生一次提交并推送；没有提交、没有 T4 结论、没有 T5 冒烟记录的批次不算完成。

**已锁定决策**：P1 成绩继续使用 `edu_enrollment.score`；P2 权限为菜单 + 按钮两级；P3 保留 H2 demo 但仅用于冒烟，真实路径走 MySQL。

---

## 1. 拆分原则

| 原则 | 判定方法 |
| --- | --- |
| 按可独立验收的交付物拆 | 任务完成后能单独演示/调用/构建，不依赖下一个任务才算“能用” |
| 单个任务 0.5–2 人天 | 小于 0.5 考虑合并；大于 2 必须继续拆（见第 5 节） |
| 一个任务一个 Agent 会话 | 任务卡输入自足，不需要与其他会话实时沟通；有歧义就停止并标记 BLOCKED |
| 输入自足 | 任务卡直接引用冻结的契约、设计、UI、schema 的**具体章节/路径**，不写“参考代码库”这类模糊输入 |
| 验收机器可判 | 构建退出码、接口 JSON 断言、页面浏览器断言、文件所有权检查；不采用“看起来正常” |
| 文件所有权清楚 | 每张卡列出创建/修改/禁止路径；共享文件只读，变更走第 5 节流程 |
| 不跨卡复用未冻结代码 | 需要其他任务的产物时，必须先把该产物合入 `develop` 并冻结，否则本卡不得依赖 |
| 结果可交接 | 输出分支、提交、证据（日志/截图/断言输出）、变更说明；下一位 Agent 不需要口头解释 |

**拆分完成的检查**
- [ ] 目标能用一句话说清，且有明确“不做什么”。
- [ ] 至少一条构建命令、一条功能断言、一条所有权检查。
- [ ] 涉及文件全部在允许范围内，且没有共享文件写权限。
- [ ] 依赖项已完成并冻结，或明确标注为阻塞。
- [ ] 估算落在 0.5–2 人天；超过则已拆，低于则已评估是否合并。

---

## 2. 可复用的拆分步骤

1. **识别交付物**
   - 以“用户能操作/接口能调用/构建能通过”为单位，不以“写某个类/某个函数”为单位。
   - 页面按“一个可验收页面或页签”拆；后端按“一个接口能力或一条加固规则”拆。

2. **定义验收**
   - 先写验收，再写实现范围。
   - 至少包含：构建命令、正常路径、异常路径、权限路径、文件所有权检查。

3. **划文件范围**
   - 列出创建、修改、禁止修改的路径。
   - 共享文件（路由、公共组件、全局样式、`package.json`、`pom.xml`、`application.yml`、`schema.sql`）默认禁止；需要改动时转为协调任务。

4. **标依赖**
   - 只标**硬依赖**：没有它就无法开始或无法验收。
   - 页面任务通常只依赖 C1.4 与冻结契约，不互相依赖；不要人为制造串行。

5. **估算工作量**
   - 简单 0.5–1 天；中等 1–1.5 天；复杂 1.5–2 天。
   - 超过 2 天按“页面/页签、读/写、API/UI、列表/表单”继续切。

6. **排波次**
   - 同一波次内的任务文件不重叠、无硬依赖。
   - 每波 6–9 个任务；波次结束统一合入 `develop`、构建、回归，再开下一波。
   - Git 与机器安排见 [task-breakdown.md](./task-breakdown.md)。

---

## 3. 本项目任务清单

**路径约定**
- 前端路径省略 `frontend/src/` 前缀。
- 后端路径省略 `backend/src/main/java/com/campus/` 前缀。
- 验收缩写：
  - `B-FE`：`cd frontend && npm ci && npm run build` 退出码 0。
  - `B-BE`：`cd backend && mvn -B clean package -DskipTests` 退出码 0。
  - `OWN`：`git diff --name-only` 的结果只包含本卡文件范围。
  - `API`：相关接口返回 `code=0`、字段符合契约；越权返回 403。
  - `PAGE`：浏览器完成指定操作，无 console error，留存截图。

### 3.1 Wave 0：设计冻结

| 编号 | 名称 | 一句话目标 | 依赖 | 人天 | 波次 | 文件范围 | 验收标准 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| G0-1 | 字段级接口契约 | 冻结所有接口的 URL、入参、出参、错误码、分页与权限码 | P1、P2 | 1.5 | W0 | `docs/api-contract.md` | 契约评审通过；每个 C 任务能定位到对应章节；无待定字段 |
| G0-2 | 表结构冻结 | 冻结表、字段、索引、枚举与初始化数据约定 | P1、P2 | 0.5 | W0 | `backend/src/main/resources/db/schema.sql`、`data.sql` | 空库执行无错误；17 张表；DBA 签字 |
| G0-3.1 | 设计规范与布局 | 产出可直接套用的色彩、间距、表格、表单、布局规范 | 无 | 1.5 | W0 | `docs/ui-spec.md`（规范/布局章节） | UI 评审通过；前端可按规范实现 |
| G0-3.2 | 页面原型与交互 | 覆盖 13 个页面的布局、空态、错误态、加载态 | G0-3.1 | 1.5 | W0 | `docs/ui-spec.md`（页面章节） | 页面走查通过；每个 C 页面有对应原型 |
| G0-4 | 测试计划与用例 | 为所有任务定义可执行的验收用例与测试数据 | G0-1、G0-2、G0-3 | 2 | W0 | `docs/test-plan.md` | 每个任务至少 1 条正常、1 条异常、1 条权限用例 |
| G0-5 | 设计联合评审 | 会签契约、schema、UI、测试计划，关闭 G0 | G0-1～G0-4 | 1 | W0 | `docs/reviews/g0.md` | BA/FA/UI/DBA/QA/CR 签字；无未决阻塞 |

### 3.2 Wave 1：骨架与后端加固

| 编号 | 名称 | 一句话目标 | 依赖 | 人天 | 波次 | 文件范围 | 验收标准 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| C1.1 | 请求封装与认证状态 | 打通 axios、token、401/403 与 auth store | G0-1、P2 | 1.5 | W1 | `api/http.ts`、`api/types.ts`、`api/auth.ts`、`stores/auth.ts` | `npx vue-tsc --noEmit`；登录/登出/401 清理的脚本断言通过；OWN |
| C1.2 | 路由、守卫与布局 | 一次性注册全部路由，完成角色菜单与路由拦截 | C1.1、G0-1 | 1.5 | W1 | `router/index.ts`、`layout/index.vue`、`layout/SidebarItem.vue` | `npx vue-tsc --noEmit`；路由表断言含全部页面与 `meta.perm`；OWN |
| C1.3 | 通用 CrudPage | 提供配置驱动的列表/搜索/分页/弹窗表单组件 | C1.1、G0-1 | 2 | W1 | `components/CrudPage.vue` | `npx vue-tsc --noEmit`；示例配置渲染/提交断言通过；OWN |
| C1.4 | 登录页与构建打通 | 接入布局与样式，完成登录页，保证前端可构建 | C1.2、C1.3 | 1 | W1 | `views/login/index.vue`、`styles/index.css`、`main.ts`、`App.vue` | B-FE；登录页可打开；OWN |
| B1.1 | 密钥外置 | 移除仓库中的数据库密码/JWT 默认密钥 | G0-5 | 0.5 | W1 | `backend/src/main/resources/application.yml` | B-BE；仓库无明文密码；外部配置可启动；OWN |
| B1.2 | 删除引用检查 | 学生/教师被引用时拒绝删除并提示 | G0-5 | 1 | W1 | `student/**`、`hr/**` | B-BE；接口断言被引用时返回业务错误；正常删除通过 |
| B1.3 | 宿舍容量校验 | 调整住宿时按目标房间重新校验容量 | G0-5 | 0.5 | W1 | `dorm/**` | B-BE；满员调整被拒绝；正常调整通过 |
| B1.4 | 选课并发控制 | 先方案后编码，消除选课超卖窗口 | 方案确认 | 1.5 | W1 | `academic/**`（方案先评审） | 方案签字；并发/重复断言通过；B-BE |
| B1.5 | 接口冒烟测试 | 登录、403、选课、成绩、分页可一键回归 | B1.1–B1.4 | 1.5 | W1 | `backend/src/test/**` | `mvn test` 通过；覆盖 5 类关键路径 |
| B1.6 | P1/P2 调整 | 按成绩模型与权限粒度决策调整 schema/接口 | P1、P2 | 1.5 | W1 | `academic/**`、`security/**`、`db/schema.sql`、`data.sql` | B-BE；契约同步更新；回归通过 |

### 3.3 Wave 2A：页面一

| 编号 | 名称 | 一句话目标 | 依赖 | 人天 | 波次 | 文件范围 | 验收标准 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| C2 | 仪表盘 | 展示统计卡片、院系分布与账单状态 | C1.4 | 1.5 | W2A | `views/dashboard/index.vue`、`api/dashboard.ts` | B-FE；卡值与 `/dashboard/stats` 一致；PAGE 无报错 |
| C3.1 | 用户管理 | 完成用户检索、分页、增改删与角色分配 | C1.4、P2 | 1.5 | W2A | `views/system/UserList.vue`、`api/systemUser.ts` | B-FE；API 增改删/唯一键断言；PAGE 可点 |
| C3.2 | 角色与菜单授权 | 完成角色 CRUD 与菜单树勾选授权 | C1.4、P2 | 2 | W2A | `views/system/RoleList.vue`、`api/systemRole.ts` | B-FE；授权保存后重新登录权限变化；PAGE 可点 |
| C4.1 | 学生档案 | 完成学生筛选、分页与院系→专业→班级级联表单 | C1.4 | 2 | W2A | `views/student/StudentList.vue`、`api/student.ts` | B-FE；级联断言；PAGE 新增/编辑/删除 |
| C5.1 | 课程管理 | 完成课程 CRUD、筛选与学分/学时校验 | C1.4 | 1 | W2A | `views/academic/CourseList.vue`、`api/course.ts` | B-FE；API 校验断言；PAGE 可点 |
| C5.2 | 开课管理 | 完成开课 CRUD、课程/教师远程选择与容量展示 | C1.4 | 1.5 | W2A | `views/academic/OfferingList.vue`、`api/offering.ts` | B-FE；容量/已选人数断言；PAGE 可点 |
| C6 | 教师档案 | 完成教师筛选、分页与增改删 | C1.4 | 1 | W2A | `views/hr/TeacherList.vue`、`api/teacher.ts` | B-FE；工号唯一断言；PAGE 可点 |
| C7.1 | 楼栋与房间 | 完成楼栋/房间管理、容量与引用删除保护 | C1.4 | 1.5 | W2A | `views/dorm/BuildingRoomTab.vue`、`api/dormBuilding.ts` | B-FE；容量/删除保护断言；PAGE 可点 |
| C8 | 学费账单 | 完成账单筛选、学生选择、金额与状态流转 | C1.4 | 1.5 | W2A | `views/finance/BillList.vue`、`api/finance.ts` | B-FE；金额/状态断言；PAGE 可点 |

### 3.4 Wave 2B：页面二

| 编号 | 名称 | 一句话目标 | 依赖 | 人天 | 波次 | 文件范围 | 验收标准 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| C3.3 | 菜单管理 | 完成菜单树表增改删与子节点删除保护 | C1.4 | 1 | W2B | `views/system/MenuList.vue`、`api/systemMenu.ts` | B-FE；树表/删除保护断言；PAGE 可点 |
| C4.2 | 组织架构 | 完成院系/专业/班级三页签 CRUD | C1.4 | 1.5 | W2B | `views/student/OrgStructure.vue`、`api/org.ts` | B-FE；引用删除保护断言；PAGE 可点 |
| C5.3 | 选课管理 | 完成选课、退课与重复/满员/关闭校验 | C1.4 | 2 | W2B | `views/academic/EnrollmentList.vue`、`api/enrollment.ts` | B-FE；API 三类错误断言；PAGE 选课/退课流程 |
| C5.4 | 成绩管理 | 完成成绩筛选、内联录入与 0–100 校验 | C1.4、P1 | 1 | W2B | `views/academic/GradeList.vue`、`api/grade.ts` | B-FE；越界分数断言；PAGE 保存成功 |
| C7.2 | 住宿分配 | 完成学生/房间选择、满员与重复入住校验 | C1.4 | 1.5 | W2B | `views/dorm/AssignmentTab.vue`、`api/dormAssignment.ts` | B-FE；满员/重复断言；PAGE 可点 |
| C9.1 | 一键启动脚本 | 一条命令启动前后端并可清理进程 | C1.4 | 1 | W2B | `scripts/dev.ps1`、`scripts/start-backend.ps1`、`scripts/start-frontend.ps1` | 脚本退出码 0；端口就绪；Ctrl+C 释放端口 |
| C9.2 | README | 写清环境、数据库、账号、启动与常见问题 | C9.1、P3 | 0.5 | W2B | `README.md` | 按 README 从零可启动；命令可复制执行 |

### 3.5 Wave 3：联调验收

| 编号 | 名称 | 一句话目标 | 依赖 | 人天 | 波次 | 文件范围 | 验收标准 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| C10.1 | 测试数据与环境 | 准备可复现的账号、角色与业务数据 | G0-4 | 0.5 | W3 | `docs/qa/test-data.md` | 数据脚本可重复执行；账号可登录 |
| C10.2 | 全量回归与权限矩阵 | 两角色走查全部页面、接口与权限 | C2–C9、B1 | 2 | W3 | `docs/qa/regression.md` | 用例全执行；401/403 符合预期；无 console error |
| C10.3 | 缺陷修复回归 | 修复 S1/S2 并回归相关路径 | C10.2 | 1 | W3 | `docs/qa/defects.md` + 原任务文件 | S1/S2 清零；回归子集通过；OWN 按原任务 |
| C10.4 | 验收记录与发布检查 | 归档证据并关闭 G3 | C10.3 | 0.5 | W3 | `docs/qa/acceptance.md` | 记录可复现；CR/QA 签字 |

---

## 4. 任务卡模板与实例

### 4.1 模板

```markdown
# 任务卡 <ID> — <名称>

## 0. 元信息
- 波次：W?
- 估算：?.? 人天
- 依赖：<任务ID / 决策>
- 分支：按 task-breakdown.md 第 12 节，`task/<ID>-<slug>`
- 执行方式：单个 Agent 会话，禁止跨会话沟通

## 1. 输入（冻结）
- 契约：`docs/api-contract.md#<anchor>`
- 设计：`docs/code-design.md#<anchor>`
- UI：`docs/ui-spec.md#<anchor>`
- Schema：`backend/src/main/resources/db/schema.sql`
- 上游产物：<路径>
- 本任务在任务清单中的行：<ID>

## 2. 目标
- 一句话目标：
- 范围内：
- 不做什么：

## 3. 文件范围
- 创建：
- 修改：
- 禁止修改（共享文件）：
- 共享文件协调点：见 task-breakdown.md 第 10.2 节

## 4. 验收（全部机器可判）
1. 构建：
2. 接口断言：
3. 页面断言：
4. 所有权：`git diff --name-only` 仅包含本卡文件
5. 证据：日志/截图/断言输出路径

## 5. 输出
- 分支与提交：从 `develop` 切 `task/<ID>-<slug>`；本批必须提交并推送，记录 commit hash
- commit message：`<type>(<scope>): <摘要>`，如 `feat(T3/B1): 增加审计字段与 /api/v1 前缀`
- 变更说明：
- 证据：
- 阻塞时：写 `BLOCKED.md`，说明契约缺口/冲突，不猜测实现

## 6. 完成定义（DoD）
- [ ] 只改本卡授权文件；共享文件未越权
- [ ] 构建/类型检查通过
- [ ] 机器验收断言通过，证据已附
- [ ] 本批已产生一次独立提交并推送，commit message 符合规范
- [ ] 已合回 `develop`，未合 `main`
- [ ] 已提交 T4 评审并关闭 S1/S2
- [ ] 已提交 T5 冒烟记录
- [ ] 无提交或推送失败未说明 = 未完成，不得进入下一批

## 7. 禁止
- 修改未授权文件、共享文件、契约、依赖清单
- 需要其他会话口头解释才能继续
- 把 token/密码写入代码、配置或日志
```

### 4.2 实例一：C1 任务包 + 可直接执行的 C1.2

> C1 合计 6 人天，**不能直接作为一张卡交给一个 Agent**。先拆成 C1.1–C1.4，再把其中一张交给单个会话。

| 子卡 | 目标 | 人天 | 验收 |
| --- | --- | --- | --- |
| C1.1 | 请求封装、API 类型、auth store | 1.5 | `npx vue-tsc --noEmit`；登录/401 断言 |
| C1.2 | 路由、守卫、布局 | 1.5 | `npx vue-tsc --noEmit`；路由表断言 |
| C1.3 | CrudPage | 2 | `npx vue-tsc --noEmit`；示例配置断言 |
| C1.4 | 登录页、样式、构建打通 | 1 | `npm run build`；登录页可打开 |

#### 可直接执行卡：C1.2 路由、权限守卫与布局

```markdown
# 任务卡 C1.2 — 路由、权限守卫与布局

## 0. 元信息
- 波次：W1
- 估算：1.5 人天
- 依赖：C1.1、G0-1、G0-3.1
- 分支：按 task-breakdown.md 第 12 节，`task/C1.2-router-layout`
- 执行方式：单个 Agent 会话

## 1. 输入（冻结）
- `docs/api-contract.md`：登录、`/auth/me`、菜单树、权限码
- `docs/code-design.md`：前端路由与权限映射、请求封装约定
- `docs/ui-spec.md`：布局、侧边栏、菜单样式
- 上游产物：`frontend/src/api/http.ts`、`frontend/src/stores/auth.ts`（C1.1）
- 路由清单：C1.2 行（本文第 3.2 节）

## 2. 目标
- 一次性注册全部页面路由，完成登录守卫、权限守卫、侧边栏与顶栏布局。
- 范围内：静态路由表、布局组件、菜单递归渲染、路由拦截。
- 不做什么：登录页、全局样式、API 请求实现、业务页面。

## 3. 文件范围
- 创建：`frontend/src/router/index.ts`、`frontend/src/layout/index.vue`、`frontend/src/layout/SidebarItem.vue`
- 修改：无
- 禁止：`main.ts`、`styles/index.css`、`api/**`、`stores/auth.ts`、`package.json`、`views/**`

## 4. 验收（全部机器可判）
1. `cd frontend && npx vue-tsc --noEmit` 退出码 0。
2. Node 断言：路由表包含 `/login`、`/dashboard` 及 C2–C8 全部页面路径；每个受保护路由 `meta.perm` 与契约一致。
3. 路由守卫断言：无 token → `/login`；有 token 未加载用户 → 调用 `/auth/me`；无权限 → `/dashboard`。
4. `git diff --name-only` 仅包含上述 3 个文件。
5. 浏览器冒烟在 C1.4 合入后执行：登录 → 布局 → 菜单按角色渲染 → 刷新保持登录。

## 5. 输出
- 分支与提交：按 task-breakdown.md 第 12 节
- 变更说明：路由清单、权限码对照
- 证据：type-check 日志、路由断言输出、截图（C1.4 后补）
- 阻塞时：写 `BLOCKED.md`，列出缺失的契约字段，不自行补接口

## 6. 禁止
- 修改 `main.ts`/全局样式（C1.4 所有）
- 修改 API 封装或 store（C1.1 所有）
- 修改任何业务页面
```

> 说明：C1.2 不单独跑 `npm run build`，因为 `main.ts` 与全局样式归 C1.4；C1.4 是 C1 的构建门禁。C1.2 用 type-check + 路由断言即可机器验收。

### 4.3 实例二：C5 任务包 + 可直接执行的 C5.3

> C5 合计 5.5 人天，拆成 4 张卡；C5.3 是其中一张，可独立交给一个 Agent。

| 子卡 | 目标 | 人天 | 验收 |
| --- | --- | --- | --- |
| C5.1 | 课程管理 | 1 | B-FE；课程 CRUD/校验 |
| C5.2 | 开课管理 | 1.5 | B-FE；容量/远程选择 |
| C5.3 | 选课管理 | 2 | B-FE；三类错误断言 + PAGE |
| C5.4 | 成绩管理 | 1 | B-FE；0–100 校验 |

#### 可直接执行卡：C5.3 选课管理

```markdown
# 任务卡 C5.3 — 选课管理

## 0. 元信息
- 波次：W2B
- 估算：2 人天
- 依赖：C1.4、G0-1；P1 不影响本卡字段
- 分支：按 task-breakdown.md 第 12 节，`task/C5.3-enrollment`
- 执行方式：单个 Agent 会话

## 1. 输入（冻结）
- `docs/api-contract.md`：选课分页、学生选项、教学班选项、选课、退课、错误码
- `docs/code-design.md`：分页与单跳关联查询、错误处理
- `docs/ui-spec.md`：列表页 + 远程选择弹窗
- 上游产物：C1.4 的 `CrudPage`、布局、路由
- 数据：`edu_enrollment`、`edu_offering`、`stu_student` 示例数据（schema/data 已冻结）

## 2. 目标
- 完成选课列表、学生/教学班远程搜索、选课与退课，并正确展示重复/满员/关闭错误。
- 范围内：页面交互、`api/enrollment.ts`、错误提示。
- 不做什么：开课管理、成绩录入、后端接口改造。

## 3. 文件范围
- 创建：`frontend/src/views/academic/EnrollmentList.vue`、`frontend/src/api/enrollment.ts`
- 修改：无
- 禁止：`router/index.ts`、`api/http.ts`、`components/CrudPage.vue`、`styles/index.css`、`package.json`、其他 `api/*.ts`

## 4. 验收（全部机器可判）
1. `cd frontend && npm ci && npm run build` 退出码 0。
2. API 断言（用 Node/PowerShell 脚本）：
   - 重复选课：`code!=0`，提示包含“已选”；
   - 教学班满员：`code!=0`，提示包含“满”；
   - 教学班关闭：`code!=0`，提示包含“关闭”；
   - 正常选课/退课：`code=0`。
3. 页面断言（Playwright/浏览器）：
   - 登录 `admin/admin123` → `/academic/enrollments`；
   - 表格加载，打开“新增选课”，选择学生与教学班，保存成功；
   - 重复选课出现错误提示；
   - 退课成功，列表刷新。
4. 无 console error。
5. `git diff --name-only` 仅包含上述 2 个文件。

## 5. 输出
- 分支与提交：按 task-breakdown.md 第 12 节
- 变更说明：页面状态、错误码映射
- 证据：构建日志、API 断言输出、页面截图
- 阻塞时：写 `BLOCKED.md`，指出契约缺少的字段/错误码

## 6. 禁止
- 修改共享路由、公共组件、全局样式
- 修改后端接口或 schema
- 依赖其他页面任务的未合入代码；选项请求必须在 `api/enrollment.ts` 内自足
```

---

## 5. 任务变更规则

### 5.1 契约变了

1. **发起变更**：写明契约章节、变更前后字段、影响的任务 ID。
2. **会签**：BA + FA（+ DBA，涉及 schema 时）确认；必要时更新契约版本。
3. **冻结受影响波次**：未开始的任务重发任务卡；进行中的任务停止，不允许“先按旧契约写完再改”。
4. **同步**：契约、后端 VO/DTO、前端类型、测试用例、任务清单一起更新。
5. **重新验收**：受影响任务重新跑构建、接口断言、页面断言。

> Agent 发现契约与实现不一致时，必须停止并标记 BLOCKED，不得自行改字段或加接口。

### 5.2 返工怎么记

每条返工记录至少包含：

| 字段 | 说明 |
| --- | --- |
| 日期 | 发生日期 |
| 任务ID | 原任务卡编号 |
| 原因分类 | 契约变更 / 缺陷 / 验收不通过 / 环境问题 / 需求变更 |
| 影响文件 | 实际改动路径 |
| 原估算 / 增量 | 例：2 人天 / +0.5 |
| 影响波次 | 是否阻塞下一波 |
| 处理人 | 修复人 |
| 证据 | 缺陷链接、失败日志、复现步骤 |

记录位置：任务卡 PR 描述 + `docs/qa/defects.md`（C10 阶段）。返工导致任务超过 2 人天时，按 5.3 重新拆。

### 5.3 拆得过大怎么再拆

**触发条件**（满足任一）：
- 估算 > 2 人天；
- 需要改 3 个以上自有文件，或需要改共享文件；
- 包含两个以上可独立验收的场景；
- 依赖两个以上未完成任务，且无法并行。

**拆分轴**
- 按页面/页签：列表页、表单弹窗、详情页。
- 按读写：查询展示、写操作、权限控制。
- 按层：API 封装、页面交互、样式适配。
- 按角色：管理员视图、普通角色视图。
- 按异常路径：正常流程、容量/重复/越权等异常。

**拆分后**
- 父任务改为“任务包”，不再分配给单个 Agent。
- 子卡重新编号（如 C5.3a/C5.3b），更新依赖、波次、文件范围。
- 每张子卡仍满足 0.5–2 人天、机器可验收、文件所有权清晰。

### 5.4 任务状态与阻塞

- 状态：`TODO → IN_PROGRESS → REVIEW → DONE`；异常进入 `BLOCKED`。
- `BLOCKED` 必须写清：缺什么契约/决策/上游产物，谁可以解除，解除前不继续编码。
- 任务完成必须附机器证据；仅有“已实现”描述不算完成。
- **每批交付必须产生一次提交并推送**：提交只包含本批相关文件，禁止混入 `.tools/`、`target/`、`node_modules/`、本地密码配置或凭据；commit message 使用 `<type>(<scope>): <摘要>`，scope 建议为 `T2/<批次ID>` 或 `T3/<批次ID>`。
- 分支固定：从 `develop` 切 `task/<ID>-<slug>`，完成后合回 `develop`，**不合 main**。
- 推送后汇报：分支名、commit 哈希、改动文件数、推送结果；失败如实说明，不绕过、不伪造。
- T2/T3 批次未提交、未过 T4、未过 T5 冒烟，不得开始下一批。

### 5.5 T1 遗留项（不阻塞当前冒烟，进入待办）

| 编号 | 遗留项 | 影响 | 处理时机 |
| --- | --- | --- | --- |
| T1-R1 | `EduCourseMapper` 分页与选项 SQL 未加 `deleted = 0` | 已逻辑删除的课程可能出现在课程列表/下拉 | 已修复（T2-B1） |
| T1-R2 | `OrgMajorMapper` 分页 SQL 未加 `deleted = 0` | 已逻辑删除的专业可能出现在专业列表 | 已修复（T2-B1） |
| T1-R3 | `SysUserMapper` 分页 SQL 未加 `deleted = 0` | 已逻辑删除的用户可能出现在用户列表 | 已修复（T2-B1） |

> 上述 3 项已在 T2-B1 修复并用真库验证；保留记录用于追溯。后续变更仍遵守 T1 作为契约唯一来源的规则。

---

## 6. 与其他文档的边界

- 本文负责：怎么拆、任务清单、任务卡、验收口径、变更规则。
- [task-breakdown.md](./task-breakdown.md) 负责：Git 分支、波次机器数、人力配置、总体周期。
- [architecture.md](./architecture.md)、[code-design.md](./code-design.md) 负责：架构、模块边界、接口与前端约定。
- 本文不重复展开 Git 分支和人力排期；执行任务卡时按 task-breakdown.md 第 12 节取分支规则。
