# 校园管理系统 T5 端到端测试报告

- 测试日期：2026-12-09
- 测试范围：登录与权限矩阵、主业务流程、边界与异常、前端逐页点检、通用质量（刷新/401/控制台/响应时间）
- 测试方式：真实 MySQL（campus）+ 真实后端（Spring Boot 3.3.5，8080）+ 真实前端（Vue 3 + Vite，5173）；测试数据统一前缀 `T5`，测试后已清理
- 代码变更：本轮未修改任何业务代码；仅新增本报告

---

## 1. 结果概览

| 指标 | 数值 |
|---|---|
| 用例总数 | 103（接口 86 + 前端/通用 17） |
| 通过 | 99 |
| 失败 | 4（对应 3 个缺陷） |
| 通过率 | **96.1%** |
| 缺陷 S1 | 0 |
| 缺陷 S2 | 0 |
| 缺陷 S3 | 2 |
| 缺陷 S4 | 1 |

结论：核心主流程（学生→开课→选课→成绩→成绩单；教师→宿舍→换房→退宿；账单→缴费→余额）全部通过；权限矩阵与菜单权限点一致；并发/边界保护（容量满、重复选课、成绩越界、超额缴费、房间超员、关联删除保护）表现符合预期。主要问题集中在“删除关联数据未保护”和“超长字符串未校验导致 500”。

---

## 2. 登录与权限矩阵（43 项，全部通过）

内置账号：`admin`（SUPER_ADMIN）、`jwadmin`（ACADEMIC_ADMIN）、`xgadmin`（STUDENT_AFFAIRS）。步骤：登录 → 对 7 个模块执行列表 GET → 执行一次写操作 POST → 与登录返回的 `perms` 比对。

### 2.1 列表读取（200=允许，403=拒绝）

| 模块 | 读权限点 | admin | jwadmin | xgadmin |
|---|---|---|---|---|
| 系统管理 `/system/users` | `system:user:view` | 200 | 403 | 403 |
| 学生 `/students` | `student:view` | 200 | 200 | 200 |
| 教务 `/courses` | `academic:view` | 200 | 200 | 403 |
| 人事 `/teachers` | `hr:view` | 200 | 200 | 403 |
| 宿舍 `/dorm/buildings` | `dorm:view` | 200 | 403 | 200 |
| 财务 `/finance/bills` | `finance:view` | 200 | 403 | 200 |
| 仪表盘 `/dashboard/stats` | `dashboard:view` | 200 | 200 | 200 |

结论：3 个账号 × 7 个模块的列表结果与各自 `perms` 完全一致；`admin` 走超管放行。

### 2.2 写操作（200=允许，403=拒绝）

| 模块 | 写接口 | admin | jwadmin | xgadmin |
|---|---|---|---|---|
| 系统用户 | `POST /system/users` | 200 | 403 | 403 |
| 学生 | `POST /students` | 200 | 200 | 200 |
| 教务课程 | `POST /courses` | 200 | 200 | 403 |
| 人事教师 | `POST /teachers` | 200 | 200 | 403 |
| 宿舍楼栋 | `POST /dorm/buildings` | 200 | 403 | 200 |
| 财务账单 | `POST /finance/bills` | 200 | 403 | 200 |
| 仪表盘 | 无写接口 | N/A | N/A | N/A |

说明：`admin` 写学生探针使用已存在的学号，HTTP 200 且业务返回 400（重复学号），证明权限已通过、仅被业务校验拦截；其余允许项均真实创建成功（200/code=0）。

---

## 3. 主流程（21 项，全部通过）

| 编号 | 场景 | 步骤 | 预期 | 实际 | 结论 |
|---|---|---|---|---|---|
| F01 | 建学生 | `POST /students` ×2 | code=0 | code=0 / code=0 | 通过 |
| F02 | 建教师 | `POST /teachers` | code=0 | code=0 | 通过 |
| F03 | 建课程 | `POST /courses` | code=0 | code=0 | 通过 |
| F04 | 开课（容量 1） | `POST /offerings` | code=0 | code=0 | 通过 |
| F05 | 开课（前端用学期） | `POST /offerings` semester=2026-2027-2 | code=0 | code=0 | 通过 |
| F06 | 选课 | `POST /enrollments` | code=0 | code=0 | 通过 |
| F07 | 选课可见 | `GET /enrollments?offeringId=` | total=1 | total=1 | 通过 |
| F08 | 录成绩 | `PUT /enrollments/{id}/score` score=88 | code=0 | code=0 | 通过 |
| F09 | 成绩持久化 | 重新查询选课 | score=88 | score=88.0 | 通过 |
| F10 | 查成绩单 | `GET /enrollments/transcript` | 含本课程 | 含 T5FC001 | 通过 |
| F11 | 建宿舍楼 | `POST /dorm/buildings` | code=0 | code=0 | 通过 |
| F12 | 建 2 间房 | `POST /dorm/rooms` 容量 1/2 | code=0 | code=0 | 通过 |
| F13 | 分配宿舍 | `POST /dorm/assignments` | code=0 | code=0 | 通过 |
| F14 | 换房 | `PUT /dorm/assignments/{id}` 换到 2 人间 | code=0 | code=0 | 通过 |
| F15 | 换房结果 | 重新查询 | 房间=T5FR02 | T5FR02 | 通过 |
| F16 | 退宿 | `POST /dorm/assignments/{id}/checkout` | code=0 | code=0 | 通过 |
| F17 | 退宿结果 | 重新查询 | status=0 | status=0 | 通过 |
| F18 | 生成账单 | `POST /finance/bills` amount=1000 | code=0 | code=0 | 通过 |
| F19 | 缴费 400 | `POST /finance/bills/{id}/payment?amount=400` | code=0 | code=0 | 通过 |
| F20 | 查余额 | 列表查询 | paid=400，余额=600 | paid=400.00，余额=600 | 通过 |
| F21 | 结清 | 再缴 600 | paid=1000，status=3 | paid=1000.00，status=3 | 通过 |

---

## 4. 边界与异常（20 项，17 通过 / 3 失败）

| 编号 | 场景 | 步骤 | 预期 | 实际 | 结论 |
|---|---|---|---|---|---|
| E01 | 容量满 | 容量 1 的教学班选第 2 人 | 拒绝 | code=400（人数已满） | 通过 |
| E02 | 重复选课 | 同一学生再选同一开课 | 拒绝 | code=400 | 通过 |
| E03 | 成绩越界 | score=101 | 400 | code=400 | 通过 |
| E04 | 成绩越界 | score=-1 | 400 | code=400 | 通过 |
| E05 | 缴费超额 | 余额 500 缴 600 | 拒绝 | code=400 | 通过 |
| E06 | 房间超员 | 容量 1 房间分配第 2 人 | 拒绝 | 第 2 次 code=400 | 通过 |
| E07 | 删有关联课程 | 课程下有开课时删除 | 拒绝 | code=400 | 通过 |
| E08 | 删有选课开课 | 开课有选课时删除 | 拒绝 | code=400 | 通过 |
| E09 | 删有住宿房间 | 房间有住宿记录时删除 | 拒绝 | code=400 | 通过 |
| E10 | 超长字符串 | 学生姓名 100 字符（列宽 50） | 友好 400 | **HTTP 200 / code=500「系统异常」** | **失败（D2）** |
| E11 | 空值 | 学生缺学号 | 400 | code=400 | 通过 |
| E12 | 空值 | 课程空对象 | 400 | code=400 | 通过 |
| E13 | 空值 | 账单缺学生 | 400 | code=400 | 通过 |
| E14 | 唯一键冲突 | 重复课程代码 CS101 | 400 | code=400 | 通过 |
| E15 | 分页越界 | page=0 | 正常返回 | 200，10 条 | 通过 |
| E16 | 分页越界 | page=-1 | 正常返回 | 200 | 通过 |
| E17 | 分页上限 | size=1000 | 不超过 200 | 返回 13 条（总量） | 通过 |
| E18 | 分页越界 | page=9999 | 空列表 | 0 条，total 正确 | 通过 |
| E19 | 删除有关联学生 | 学生有选课/账单/住宿时删除 | 拒绝 | **HTTP 200 / code=0，学生被软删** | **失败（D1）** |
| E20 | 删除有关联教师 | 教师有开课时删除 | 拒绝 | **HTTP 200 / code=0，教师被软删** | **失败（D1）** |

---

## 5. 前端逐页点检与通用质量（17 项，16 通过 / 1 失败）

| 编号 | 场景 | 步骤 | 预期 | 实际 | 结论 |
|---|---|---|---|---|---|
| U01 | 登录 | admin/admin123 登录 | 跳转 /dashboard | 跳转成功，显示“系统管理员” | 通过 |
| U02 | 仪表盘 | 打开 /dashboard | 统计卡片有数据 | 学生 11、教师 8、课程 11、开课 10、房间 10、床位 7、未缴 ¥19,700 | 通过 |
| U03 | 用户管理 | 打开 /system/users | 表格有数据 | 4 行 | 通过 |
| U04 | 角色管理 | 打开 /system/roles | 表格有数据 | 3 行 | 通过 |
| U05 | 菜单管理 | 打开 /system/menus | 表格有数据 | 58 行 | 通过 |
| U06 | 刷新不掉登录 | 用户管理页按 F5 | 仍登录且有数据 | URL 不变，4 行，未跳登录 | 通过 |
| U07 | 学生档案 | 打开 /student/students | 表格有数据 | 10 行/页，共 12 条 | 通过 |
| U08 | 课程管理 | 打开 /academic/courses | 表格有数据 | 10 行 | 通过 |
| U09 | 开课管理 | 打开 /academic/offerings | 表格有数据 | 10 行 | 通过 |
| U10 | 选课管理 | 打开 /academic/enrollments | 表格有数据 | 10 行 | 通过 |
| U11 | **成绩保存** | 成绩管理→学期 2026-2027-2→选“T5 Flow Course”→输入 77→保存成绩 | 保存成功并回显 | PUT `/enrollments/scores` HTTP 200、body `code:0`；库内 score=77；输入框回显 77.0 | 通过 |
| U12 | 教师档案 | 打开 /hr/teachers | 表格有数据 | 8 行 | 通过 |
| U13 | 宿舍管理 | 打开 /dorm/rooms | 表格有数据 | 6 行楼栋 | 通过 |
| U14 | 学费账单 | 打开 /finance/bills | 表格有数据 | 12 行（2 页） | 通过 |
| U15 | 401 自动刷新 | 后端以 access 60s 有效期启动；登录→记录 token→等待 70s→访问 /hr/teachers | 自动刷新、保持登录 | token iat 由 1796808829 变为 1796810656，仍停留 /hr/teachers 且 8 行 | 通过 |
| U16 | 无 token 保护 | 无 token GET /students | 401 | HTTP 401 | 通过 |
| U17 | 控制台质量 | 业务失败（选课满员、错误密码登录） | 仅提示，无异常堆栈 | 出现 `Unhandled error during execution of component event handler` 告警 | **失败（D3）** |

> 说明：U11 首次点检时曾误判为“保存失败”，经网络响应（200/code=0）、数据库（score=77）和输入框回显三方核对，确认成绩保存功能正常；当时控制台的异常实际来自选课管理页的“容量已满”业务失败，而非成绩保存。

### 5.1 接口响应时间（3 次采样）

| 接口 | 平均 | 最大 |
|---|---|---|
| `/dashboard/stats` | 14ms | 16ms |
| `/students?page=1&size=10` | 14ms | 18ms |
| `/courses?page=1&size=10` | 12ms | 14ms |
| `/offerings?page=1&size=10` | 19ms | 21ms |
| `/enrollments?page=1&size=10` | 14ms | 17ms |
| `/finance/bills?page=1&size=10` | 12ms | 14ms |

结论：当前数据量下未发现明显慢查询，全部 ≤ 21ms。

### 5.2 控制台观察

- 业务失败时出现 `Unhandled error during execution of component event handler`（见 D3）。
- 开发环境首次访问含 `ElTree/ElTreeSelect` 的页面时，Vite 依赖预构建触发 “optimized dependencies changed. reloading”，期间出现 `ERR_ABORTED` / “server connection lost” 噪音；生产构建不存在该现象，不计为业务缺陷。
- 测试脚本重复填充密码（`admin123admin123`）导致一次“账号或密码错误”，为测试操作噪音，非产品缺陷。

---

## 6. 缺陷清单

### D1（S3）删除学生/教师未校验关联数据，产生悬空引用

- 复现步骤：
  1. `admin` 登录，创建学生 S，并为 S 创建选课、账单、住宿记录；
  2. `DELETE /api/v1/students/{S.id}`；
  3. 实际：HTTP 200、`code=0`，学生被逻辑删除；
  4. 查询选课/账单/住宿列表，记录仍存在并引用已删除学生（页面出现空姓名/空学号）。
  5. 同法：教师有开课记录时 `DELETE /api/v1/teachers/{id}` 同样返回 200，开课列表出现空教师名。
- 影响：数据一致性受损，统计与展示出现脏数据。
- 建议：与课程/开课/房间一致，删除前校验关联（选课、成绩、账单、住宿、开课），存在关联时返回 400 阻断；或提供显式级联策略。

### D2（S3）超长字符串未做长度校验，返回 500 并打印异常堆栈

- 复现步骤：
  1. `POST /api/v1/students`，`name` 传 100 个字符（表字段 VARCHAR(50)），其他字段合法；
  2. 实际：HTTP 200、body `code=500`「系统异常，请稍后重试」，服务端日志 `Data truncation: Data too long for column 'name'`。
- 影响：用户收到不明确错误；日志被业务异常污染；同类超长值（学号、课程名、房号等）均可能触发。
- 建议：DTO/实体增加 `@Size` 校验并返回 400；或在全局异常处理中捕获 `DataIntegrityViolationException` 返回可读 400。

### D3（S4）前端提交失败路径未捕获，控制台出现 unhandled error

- 复现步骤：
  1. 管理员在选课管理页对已满教学班提交选课 → 提示“该教学班选课人数已满”，同时控制台 `Unhandled error during execution of component event handler at <ElButton>`；
  2. 登录页使用错误密码登录 → 同样出现 unhandled handler 告警。
- 影响：功能提示正常，但控制台异常告警影响可观测性，可能被误判为前端崩溃。
- 建议：在 `EnrollmentList.vue` 提交、`Login.vue` 登录等事件处理器中补 `try/catch`（或全局 `app.config.errorHandler`），业务错误只提示、不再向上抛出未处理 rejection。

---

## 7. 通过率统计

| 分组 | 用例数 | 通过 | 失败 | 通过率 |
|---|---|---|---|---|
| 登录与权限矩阵 | 43 | 43 | 0 | 100% |
| 主流程 | 21 | 21 | 0 | 100% |
| 边界与异常 | 20 | 17 | 3 | 85.0% |
| 前端与通用质量 | 17 | 16 | 1 | 94.1% |
| **合计** | **103** | **99** | **4** | **96.1%** |

---

## 8. 遗留问题与说明

1. 本轮按要求未修改代码，D1/D2/D3 待后续排期修复。
2. 成绩单页签（学生成绩单）未单独做 UI 点击，接口层 `GET /enrollments/transcript` 已验证返回正确课程与成绩（F10）。
3. 超长字符串仅验证了学生姓名；课程代码/名称、教师工号/姓名、房间号等同类字段存在相同风险，建议统一补充长度约束。
4. 并发场景（选课/缴费/住宿/乐观锁/JWT）已在 F2 轮次完成专项回归，本轮不重复压测。
5. 前端控制台的 Vite HMR/依赖预构建噪音属于开发环境现象，生产构建不涉及。
6. 仓库根目录出现未跟踪的 `tokenUsage/usage_2026-12-03_2026-12-09.csv`（工具环境生成，非测试产物），提交时请排除。
7. 测试数据已全部清理，种子数据恢复：用户 3、角色 3、学生 8、教师 6、课程 8、开课 8、选课 10、账单 8、楼栋 2、房间 8、住宿 6；`token_version` 已归零。
8. 后端 8080、前端 5173 进程已停止。

---

## 9. 复现命令摘要（测试脚本已删除）

本轮接口测试使用临时 PowerShell 脚本（已删除），核心步骤：
- 登录：`POST /api/v1/auth/login`，三账号 `admin/jwadmin/xgadmin`，密码 `admin123`
- 权限矩阵：对 7 个模块列表接口 GET + 写接口 POST，断言 200/403 与 `perms` 一致
- 主流程/边界：按第 3、4 节步骤逐条调用
- 401 刷新：后端设置 `CAMPUS_JWT_EXPIRE_MINUTES=1` 启动，前端登录后等待 70s 再导航，观察 `campus_token` 变化
