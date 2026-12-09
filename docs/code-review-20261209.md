# 校园管理系统代码评审报告（T4）

- 评审日期：2026-12-09
- 评审范围：T1 收口以来的全部改动，后端 `backend/src/main/java/com/campus/**`，前端 `frontend/src/**`
- 评审方式：只读静态审查；本次未修改业务代码，未执行任何 Git 写操作
- 参考基线：`docs/architecture.md`、`docs/code-design.md`、`db/schema.sql`、`db/data.sql`
- 结论：**不建议直接按当前状态上线**。共发现 S1（阻断）2 项、S2（严重）9 项、S3（一般）11 项、S4（建议）6 项。

> 说明：此前 T2-B4 的 `type-check`、`build`、Maven 打包、34 项 API 校验和 3 个页面浏览器验证均通过，但这些验证主要覆盖功能主线，未覆盖刷新会话、并发写入和越权读取，因此不能替代本报告中的风险结论。

## 一、分级标准

| 等级 | 含义 |
| --- | --- |
| S1 阻断 | 直接导致核心功能不可用，或可未授权访问敏感数据，必须上线前修复 |
| S2 严重 | 可造成资金/名额/成绩等数据错误、越权提升或难以恢复的数据损坏 |
| S3 一般 | 特定场景下的功能缺陷、一致性问题或安全加固项 |
| S4 建议 | 性能、可维护性、可观测性和代码规范改进 |

## 二、S1 阻断问题

### S1-1 页面刷新后登录态被覆盖为 `undefined`，后续请求全部 401

- 文件：
  - `backend/src/main/java/com/campus/auth/service/AuthService.java:50-56`
  - `backend/src/main/java/com/campus/auth/vo/LoginVO.java:9-15`
  - `frontend/src/stores/auth.ts:30-39`
  - `frontend/src/stores/auth.ts:45-48`
  - `frontend/src/router/index.ts:82-89`
- 问题：
  - `/auth/me` 复用 `LoginVO`，但 `AuthService.me()` 只调用 `build(user)`，没有设置 `token`。
  - 前端 `applyLoginResult()` 无条件执行 `token.value = result.token` 和 `setToken(result.token)`。
  - 页面刷新时，路由守卫先因 localStorage 中存在 token 判定已登录，随后调用 `ensureLoaded()`，`fetchMe()` 返回无 token 的结果，于是内存 token 变为 `undefined`，localStorage 被写成字符串 `"undefined"`。
  - 后续请求发送 `Authorization: Bearer undefined`，服务端返回 401，用户被强制跳回登录页。
- 影响：任意页面按 F5 后会话失效，核心功能不可用；这是当前最优先的阻断问题。
- 修复建议：
  - `applyLoginResult()` 只在 `result.token` 存在时更新 token 和 localStorage。
  - 为 `/auth/me` 定义独立类型（如 `MeResult = Omit<LoginResult, 'token'>`），或把 `LoginResult.token` 改为可选。
  - 增加“刷新页面后仍保持登录并可继续调用接口”的端到端回归用例。

### S1-2 所有 GET 读接口默认放行，任何已登录用户可读取敏感数据

- 文件：
  - `backend/src/main/java/com/campus/security/AuthInterceptor.java:60-68`
  - `backend/src/main/java/com/campus/system/controller/SysUserController.java:29-34`
  - `backend/src/main/java/com/campus/finance/controller/BillController.java:31-40`
  - `backend/src/main/java/com/campus/student/controller/StudentController.java:32-50`
  - `backend/src/main/java/com/campus/dorm/controller/DormController.java:41-51、74-86、109-115`
  - `backend/src/main/java/com/campus/academic/controller/EnrollmentController.java:34-41、71-75`
  - `backend/src/main/java/com/campus/dashboard/controller/DashboardController.java:21-24`
- 问题：拦截器只有在方法/类上存在 `@RequirePermission` 时才校验权限，未标注的接口只校验“是否登录”。目前几乎所有分页、详情、下拉选项和成绩单接口都未标注权限码；菜单表中的 `system:user:list`、`finance:bill:list`、`student:student:list`、`dorm:view`、`academic:grade:list` 等读权限完全没有被后端使用。
- 影响：`jwadmin`、`xgadmin` 等非超管账号可以直接调用 `/api/v1/system/users`、`/api/v1/finance/bills`、`/api/v1/students`、`/api/v1/dorm/assignments`、`/api/v1/enrollments/transcript?studentId=x` 等接口，读取超出菜单授权的数据；前端 `v-perm` 只隐藏按钮，无法阻止直接调用。成绩单接口还可读取任意学生成绩。
- 修复建议：
  - 后端改为默认拒绝：未显式声明公开的接口一律要求权限；或为所有 GET 接口补齐 `@RequirePermission`。
  - 列表、详情、选项、导出、成绩单分别使用对应 `:list`/`:view` 权限码，并为 `/transcript` 增加“本人或管理员”校验。
  - 增加接口级授权测试：用无权限账号逐个调用 GET 接口，预期 403。

## 三、S2 严重问题

### S2-1 选课“先查人数再插入”，并发下会超卖

- 文件：`backend/src/main/java/com/campus/academic/service/EnrollmentService.java:38-59`
- 问题：`enroll()` 先 `countActiveByOffering()` 再 `save()`，方法没有 `@Transactional`，也没有对教学班行加锁；两个请求可同时读到“未满”，随后都插入成功。数据库唯一键只约束 `(student_id, offering_id)`，不能约束容量。
- 影响：热门课程实际选课人数超过容量，且难以自动修复。
- 修复建议：
  - 使用事务 + `SELECT ... FOR UPDATE` 锁定 `edu_offering` 行后再计数和插入。
  - 或在 `edu_offering` 上维护 `selected_count`，用条件更新原子扣减：`UPDATE ... SET selected_count = selected_count + 1 WHERE id = ? AND selected_count < capacity`，受影响行数为 0 时返回“已满”。
  - 同时校验学生存在且状态正常。

### S2-2 缴费为非原子读改写，重复提交可导致金额错乱

- 文件：`backend/src/main/java/com/campus/finance/service/BillService.java:49-69`
- 问题：`pay()` 先读取 `paidAmount`，计算余额，再 `updateById()` 写回；没有事务、行锁、版本结果校验或幂等键。两个并发请求可同时通过余额校验，后写覆盖先写，造成缴费记录丢失/少计；重复点击也可能重复登记。
- 影响：财务金额不可信，无法对账；属于资金类高风险问题。
- 修复建议：
  - 使用原子条件更新：`UPDATE fin_bill SET paid_amount = paid_amount + ? WHERE id = ? AND paid_amount + ? <= amount AND status <> 3`，受影响行数为 0 时返回余额不足或已结清。
  - 增加缴费流水表，记录每次缴费金额、时间、操作人、幂等请求号，并给请求号加唯一约束。
  - `pay()` 增加 `@Transactional`，前端按钮增加防重复提交和请求幂等 ID。

### S2-3 住宿分配/调宿同样存在并发超员与重复在住

- 文件：
  - `backend/src/main/java/com/campus/dorm/service/DormAssignmentService.java:37-51`
  - `backend/src/main/java/com/campus/dorm/service/DormAssignmentService.java:53-72`
  - `backend/src/main/java/com/campus/dorm/service/DormAssignmentService.java:112-135`
- 问题：`create()`/`update()` 先统计在住人数和是否重复，再 `save()`/`update()`，没有事务和房间行锁。两个请求可同时占用最后一个床位；同一学生并发提交也可产生两条“在住”记录。数据库唯一键 `(room_id, bed_no)` 只在填写了床位号且床位相同时生效。
- 影响：房间超员、学生重复在住，后续退宿/统计会出现负数或错误占用。
- 修复建议：
  - 事务内对 `dorm_room` 行执行 `SELECT ... FOR UPDATE`，在锁内完成容量、床位、重复在住校验和写入。
  - 为“同一学生最多一条在住记录”增加数据库层约束（如活动记录表或生成列唯一索引）。
  - 调宿时在同一事务内完成释放旧床位和占用新床位。

### S2-4 乐观锁实际未生效：失败结果被忽略，部分更新根本没有传 version

- 文件：
  - `backend/src/main/java/com/campus/config/MybatisPlusConfig.java:16-22`
  - `backend/src/main/java/com/campus/hr/service/TeacherService.java:46-55`
  - `backend/src/main/java/com/campus/student/service/StudentService.java:50-65`
  - `backend/src/main/java/com/campus/academic/service/CourseService.java:63`
  - `backend/src/main/java/com/campus/academic/service/OfferingService.java:59、74`
  - `backend/src/main/java/com/campus/dorm/service/DormRoomService.java:68`
  - `backend/src/main/java/com/campus/finance/service/BillService.java:46、69`
  - `backend/src/main/java/com/campus/system/service/SysUserService.java:83、98`
  - `backend/src/main/java/com/campus/system/service/SysMenuService.java:73`
  - `backend/src/main/java/com/campus/student/controller/OrgController.java:61-64、96-99、131-134`
- 问题：
  - 拦截器已启用 `OptimisticLockerInnerInterceptor`，但所有 `updateById()`/`update()` 的布尔返回值都被忽略；版本冲突时 SQL 影响 0 行，接口仍返回成功。
  - `OrgController` 的部门/专业/班级更新直接把请求体 `setId()` 后 `updateById()`，没有从数据库加载当前 `version`。请求不传 version 时乐观锁条件直接失效。
  - 客户端可自行传 `version` 字段，服务端未统一覆盖，存在绕过风险。
- 影响：并发编辑同一学生、教师、账单、房间时静默丢失更新；调用方误以为保存成功，无法通过重试解决。
- 修复建议：
  - 统一封装更新方法：加载服务端现有版本，执行更新并检查返回值，失败时抛出 409/业务异常。
  - `OrgController` 改为调用 service 的 update 方法，禁止直接 `updateById(entity)`。
  - 所有入参 DTO 不接收 `version`/审计字段，由服务端维护。

### S2-5 拥有用户编辑权限即可给自己分配超管角色或重置管理员密码

- 文件：
  - `backend/src/main/java/com/campus/system/service/SysUserService.java:70-88`
  - `backend/src/main/java/com/campus/system/service/SysUserService.java:90-99`
  - `backend/src/main/java/com/campus/system/controller/SysUserController.java:43-56`
  - `frontend/src/views/system/UserList.vue:84-95、98-117、264-268`
- 问题：
  - `update()` 直接信任请求中的 `roleIds`，删除并重建用户角色，没有校验角色是否存在、是否允许分配，也没有限制“只有超管能分配超管角色”。
  - `resetPassword()` 允许把任意用户（包括 `id=1` 内置管理员）的密码重置为默认值，不需要原密码或二次确认。
  - 前端角色下拉会把 `SUPER_ADMIN` 暴露给有用户编辑权限的人。
- 影响：`system:user:edit` 权限可被用于纵向提权，接管系统；也可通过重置管理员密码接管账号。
- 修复建议：
  - 角色分配单独授权（仅 `SUPER_ADMIN` 或专用 `system:user:assign-role` 权限），服务端校验角色存在且调用者有权授予。
  - 保护 `id=1`：禁止改角色、禁用、删除、重置密码，除非当前用户就是超管并要求重新认证。
  - 重置密码使用独立权限码，增加操作审计。

### S2-6 JWT 密钥硬编码、权限写入 token 且无失效机制

- 文件：
  - `backend/src/main/resources/application.yml:33-37`
  - `backend/src/main/java/com/campus/security/JwtUtil.java:27-39`
  - `backend/src/main/java/com/campus/security/AuthInterceptor.java:47-58`
  - `backend/src/main/java/com/campus/auth/controller/AuthController.java:35-38`
- 问题：
  - JWT 密钥是仓库内固定演示值，未通过环境变量注入；源码或构建产物泄露即可伪造任意用户/权限的 token。
  - `roles`、`perms` 写入 token 且有效期 8 小时；角色调整、停用、删除用户后，旧 token 仍然有效，直到自然过期。
  - `/auth/logout` 是空实现，服务端无法吊销 token。
- 影响：账号停用/权限回收不能立即生效；token 一旦泄露，8 小时内可直接访问系统。
- 修复建议：
  - 密钥改为环境变量/密钥管理服务注入，长度不少于 32 字节，并提供轮换方案。
  - 缩短 access token 有效期并引入 refresh token；或维护 token 版本号/Redis 黑名单。
  - 每次请求校验用户状态、token 版本或权限版本，登出时写入失效标记。

### S2-7 菜单更新只校验“父节点不能是自身”，可制造循环和孤立菜单

- 文件：`backend/src/main/java/com/campus/system/service/SysMenuService.java:61-73`、`35-52`
- 问题：`update()` 只判断 `menu.id != parentId`，没有校验父节点是否存在，也没有判断父节点是否位于当前菜单的子树中。将 A 的父节点设为 A 的后代 B，会形成循环；`buildTree()` 不会把该子树挂到根节点，整段菜单从树中消失。父节点设为不存在的 ID 也会产生不可见菜单。
- 影响：一次错误编辑即可让菜单树部分或全部消失，且难以在 UI 中恢复。
- 修复建议：
  - 校验 `parentId == 0` 或父菜单存在。
  - 从目标父节点向上遍历，若遇到当前菜单则拒绝。
  - 限制根节点的父节点只能为 0，并在事务内完成更新。

### S2-8 缺少引用完整性：可产生不存在的学生/课程/教师关联和删除后孤儿数据

- 文件：
  - `backend/src/main/resources/db/schema.sql:64-90、147-170、212-226、289-324`（关联表均无外键）
  - `backend/src/main/java/com/campus/academic/service/EnrollmentService.java:38-58`
  - `backend/src/main/java/com/campus/academic/service/OfferingService.java:77-93`
  - `backend/src/main/java/com/campus/student/controller/StudentController.java:66-69`
- 问题：
  - `enroll()` 没有校验 `studentId` 是否存在、是否在读。
  - `OfferingService.validate()` 只校验 ID 大于 0，没有校验课程/教师存在。
  - 删除学生时没有检查在住记录、账单、选课记录，直接逻辑删除；账单/住宿/成绩查询仍按 ID 关联，历史页面可能出现“已删除学生”的数据。
  - 数据库没有外键约束兜底。
- 影响：产生孤儿记录、错误统计和无法解释的列表数据；后续清理成本高。
- 修复建议：
  - 创建/更新时校验关联实体存在且状态有效。
  - 删除主数据前检查活动业务数据；有历史数据时改为“停用”而不是删除。
  - 评估增加外键或至少在文档中明确“应用层保证”的边界，并补充数据巡检 SQL。

### S2-9 成绩录入一次拉取 500 条，但后端分页上限 200，超出部分被静默截断

- 文件：
  - `frontend/src/views/academic/GradeList.vue:60-82`
  - `backend/src/main/java/com/campus/config/MybatisPlusConfig.java:19-20`
  - `backend/src/main/java/com/campus/common/PageResult.java:16-23`
- 问题：前端固定 `size: 500` 请求教学班名单，后端分页插件 `maxLimit=200` 会静默改为 200；前端只渲染 `data.records`，没有分页也没有提示。超过 200 人的教学班，剩余学生无法录入成绩，保存时也不会处理。
- 影响：大教学班成绩漏录，且用户无法感知。
- 修复建议：
  - 成绩录入改为分页加载，或在后端提供不分页的、带明确上限和总数校验的名单接口。
  - 后端对 `size > maxLimit` 直接返回 400，而不是静默截断。
  - 保存接口校验提交条数与名单总数是否一致。

## 四、S3 一般问题

### S3-1 自定义 SQL 关联查询遗漏逻辑删除过滤

- 文件：
  - `backend/src/main/java/com/campus/finance/mapper/FinBillMapper.java:17-20`
  - `backend/src/main/java/com/campus/dorm/mapper/DormAssignmentMapper.java:17-22`
  - `backend/src/main/java/com/campus/academic/mapper/EduEnrollmentMapper.java:22-26、52-56`
  - `backend/src/main/java/com/campus/hr/mapper/HrTeacherMapper.java:19-21、39-42`
  - `backend/src/main/java/com/campus/student/mapper/StuStudentMapper.java:20-24、44-48`
  - `backend/src/main/java/com/campus/student/mapper/OrgMajorMapper.java:19-21`
  - `backend/src/main/java/com/campus/student/mapper/OrgClassMapper.java:19-22`
- 问题：主表大多过滤了 `deleted=0`，但 LEFT JOIN 的 `stu_student`、`dorm_room`、`edu_offering`、`edu_course`、`hr_teacher`、`org_dept` 等未过滤。逻辑删除后的关联数据仍会参与查询、显示名称或进入统计。
- 影响：已删除课程/教学班仍出现在选课与成绩单中；已删除学生/房间仍出现在账单和住宿列表中；统计口径不一致。
- 修复建议：明确历史展示策略。对“当前有效数据”查询，所有关联表补充 `AND x.deleted = 0`；对“历史快照”场景，改为冗余存储名称或使用专门的归档查询。

### S3-2 更新时 null 字段被忽略，无法清空手机号、邮箱、备注、截止日期等

- 文件：
  - `backend/src/main/java/com/campus/hr/service/TeacherService.java:46-55`
  - `backend/src/main/java/com/campus/student/service/StudentService.java:50-65`
  - `backend/src/main/java/com/campus/dorm/service/DormRoomService.java:53-68`
  - `backend/src/main/java/com/campus/finance/service/BillService.java:38-46`
  - `backend/src/main/java/com/campus/academic/service/CourseService.java:55-63`
- 问题：MyBatis-Plus 默认 `NOT_NULL` 更新策略；前端清空可选字段后提交 `null`，`updateById()` 不会把该列写成 NULL，旧值被保留。
- 影响：用户以为已经清空，实际仍保留旧数据；影响隐私和财务截止日期等字段。
- 修复建议：对需要支持清空的字段使用显式 `UpdateWrapper.set(column, null)`，或配置字段级更新策略；前端明确区分“未修改”和“清空”。

### S3-3 房间删除被历史退宿记录永久阻塞；调宿对已退宿记录仍做在住校验

- 文件：
  - `backend/src/main/java/com/campus/dorm/service/DormRoomService.java:103-110`
  - `backend/src/main/java/com/campus/dorm/service/DormAssignmentService.java:53-72`
- 问题：删除房间时统计该房间的全部住宿记录（包括 `status=0` 的历史退宿），只要曾经住过人就永远不能删除房间。调宿/编辑接口无论目标记录是否已退宿，都执行满员和重复在住校验，编辑历史记录可能被“已满员”错误拦截。
- 影响：房间无法正常下架；历史数据无法修正。
- 修复建议：删除房间时只检查在住记录，或改为“停用房间 + 保留历史”；编辑已退宿记录时跳过容量/重复在住校验，或拆分为独立的历史修正接口。

### S3-4 成绩无法清空，批量保存可能部分成功却返回成功

- 文件：
  - `frontend/src/views/academic/GradeList.vue:41-47、74-78、91-98`
  - `backend/src/main/java/com/campus/academic/service/EnrollmentService.java:61-75`
- 问题：加载时把 `score=null` 转成 `undefined`，保存时只提交 `typeof === 'number'` 的项；用户清空成绩输入框后，该学生不会进入提交列表，服务端旧成绩保持不变。`updateScores()` 通过 `this.updateScore()` 自调用，且忽略 `updateById` 结果，版本冲突时部分更新但整体仍返回成功。
- 影响：成绩无法撤销；批量录入在并发或异常时出现部分保存，用户无法判断是否需要重试。
- 修复建议：明确约定 `null` 表示清空并提交；批量接口逐条检查受影响行数，冲突时整体回滚；前端显示成功条数与总数。

### S3-5 账单没有业务唯一约束，可重复创建同一学生、学期、费用类型账单

- 文件：
  - `backend/src/main/resources/db/schema.sql:307-324`
  - `backend/src/main/java/com/campus/finance/service/BillService.java:33-36`
- 问题：`fin_bill` 只有主键和 `student_id` 索引，没有 `(student_id, semester, fee_type)` 唯一约束；`create()` 也不查重。
- 影响：误操作或重复提交会产生重复账单，导致学生被重复收费或统计翻倍。
- 修复建议：增加业务唯一键（需与逻辑删除策略配合，例如 `deleted` 参与唯一键或单独活动账单表），创建时先查重并返回明确提示。

### S3-6 入参校验不足：实体直收、无长度/状态/极值校验

- 文件：
  - `backend/src/main/java/com/campus/student/controller/StudentController.java:52-64`
  - `backend/src/main/java/com/campus/finance/controller/BillController.java:42-54`
  - `backend/src/main/java/com/campus/dorm/controller/DormController.java:53-65、88-100、117-129`
  - `backend/src/main/java/com/campus/student/controller/OrgController.java:52-57、87-92、122-127`
- 问题：大量控制器直接接收实体，未使用 `@Valid` + Bean Validation；字段长度只由数据库列限制（如 30/50/100），超长字符串会触发数据库异常并返回 500；`status` 等字段可被传入任意数字；前后空格未统一 trim。
- 影响：异常提示不友好，可能出现截断或 500；非法状态进入数据库后影响列表和统计。
- 修复建议：为每个写接口定义请求 DTO，添加 `@NotBlank`、`@Size`、`@Pattern`、`@Min/@Max` 等约束；状态字段使用枚举或白名单校验；统一 trim 和长度校验。

### S3-7 前端确认框、初始化请求的 Promise 未处理，取消操作产生未捕获异常

- 文件：
  - `frontend/src/views/system/UserList.vue:139-157、159-161`
  - `frontend/src/views/academic/EnrollmentList.vue:116-126、128-132`
  - `frontend/src/views/academic/GradeList.vue:133-136`
  - `frontend/src/views/dorm/DormManage.vue:179-190、247、366-386、389-392`
  - `frontend/src/views/hr/TeacherList.vue:172-178、181-184`
  - `frontend/src/views/finance/BillList.vue:193-199、238-241`
- 问题：`ElMessageBox.confirm()` 在用户点击“取消”时会 reject，多数调用没有 `try/catch` 或 `.catch()`；`onMounted(async () => { await ... })` 失败时也没有错误边界。表现为控制台未处理 Promise 拒绝，部分页面初始化失败后无提示。
- 影响：产生噪声和潜在未捕获异常，影响可观测性；取消删除时可能出现非预期行为。
- 修复建议：封装 `confirmAction()` 统一捕获取消；`onMounted` 使用 `try/catch` 或统一错误处理；对非关键初始请求使用 `Promise.allSettled`。

### S3-8 前端类型定义与后端契约存在漂移

- 文件：
  - `frontend/src/api/types.ts:10-16`
  - `frontend/src/api/student.ts:4-9`
  - `frontend/src/api/system.ts:4`（重复定义 `PageData`）
  - `frontend/src/api/hr.ts`、`dorm.ts`、`finance.ts`（均从 student 引入 `PageData`）
  - `frontend/src/api/auth.ts:9-12`
- 问题：`types.ts` 中的 `PageResult` 使用 `current/pages`，后端 `PageResult` 实际返回 `page/size`，该类型已不再匹配；`PageData` 在多个文件中重复定义；`LoginResult` 要求 `token`，但 `/auth/me` 实际不返回，直接导致 S1-1。
- 影响：类型检查无法发现真实契约错误，后续接口字段调整容易遗漏。
- 修复建议：按后端 `R`、`PageResult` 和 VO 维护单一类型源；删除未使用的 `PageResult`；`/auth/me` 使用独立类型；可考虑从 OpenAPI 生成前端类型。

### S3-9 菜单指向不存在的 `student/OrgStructure` 组件

- 文件：
  - `backend/src/main/resources/db/data.sql:34`
  - `frontend/src/router/index.ts:8-13`
- 问题：菜单 `/student/org` 的 `component` 为 `student/OrgStructure`，但 `frontend/src/views/student/` 下不存在该文件；`resolveView()` 会回退到 `Placeholder.vue`。
- 影响：用户从菜单进入“组织架构”只能看到占位页，而后端 `/api/v1/org/**` 已具备接口，功能闭环不完整。
- 修复建议：补齐组织架构页面，或暂时移除该菜单并同步 `sys_menu` 数据。

### S3-10 CORS 允许任意来源并携带凭证

- 文件：`backend/src/main/java/com/campus/config/WebConfig.java:26-32`
- 问题：`allowedOriginPatterns("*")` 与 `allowCredentials(true)` 同时开启。
- 影响：任意站点都可向 API 发起带凭证的跨域请求；虽然当前使用 Authorization 头而非 Cookie，降低了直接风险，但仍不符合最小信任原则，且会放大 XSS/钓鱼场景。
- 修复建议：通过配置项维护允许的前端域名白名单；生产环境关闭通配符。

### S3-11 默认弱密码与统一演示口令

- 文件：
  - `backend/src/main/java/com/campus/system/service/SysUserService.java:59-62、96`
  - `backend/src/main/resources/db/data.sql:3-6、82-85`
- 问题：创建用户不传密码时默认 `123456`，重置密码不带参数时也回退为 `123456`；三个内置账号使用同一 BCrypt 哈希，口令均为 `admin123`，且无首次登录强制修改。
- 影响：弱口令可被暴力尝试或内部误用；演示账号进入生产会直接形成后门。
- 修复建议：随机生成初始密码并通过安全渠道下发；增加密码复杂度、长度和历史校验；首次登录强制修改；生产初始化脚本不创建演示账号或要求首次启动修改。

## 五、S4 建议项

### S4-1 关键字查询全部使用前置通配符，索引缺失与冗余并存

- 文件：
  - 所有 Mapper 的 `LIKE CONCAT('%', #{keyword}, '%')`，例如 `EduEnrollmentMapper.java:28-31`、`DormRoomMapper.java:26-27`、`FinBillMapper.java:23-25`
  - `backend/src/main/resources/db/schema.sql:326-342`
- 问题：前置 `%` 无法使用普通 B-Tree 索引，数据量上来后列表查询会全表扫描。`fin_bill` 缺少 `(status, semester)`、`fee_type` 相关索引，`edu_offering` 缺少 `(semester, status)` 索引；同时 `idx_user_role_user` 与唯一键 `(user_id, role_id)` 重复，`idx_assignment_room` 与唯一键 `(room_id, bed_no)` 重复。
- 修复建议：按真实查询模式补复合索引；关键字搜索改为前缀匹配、全文索引或独立搜索服务；删除冗余索引，避免写放大。

### S4-2 Dashboard 查询缺少关联删除过滤，且多次串行查询

- 文件：`backend/src/main/java/com/campus/dashboard/mapper/DashboardMapper.java:37-41`
- 问题：`occupiedBeds()` 只统计 `dorm_assignment.status=1`，没有排除已删除房间/学生；`billStatusCount()` 用 `ELSE '已缴清'` 兜底未知状态，脏数据会被统计成已缴清。Dashboard 多个统计项分多次查询。
- 修复建议：补充 `deleted=0` 和关联表状态过滤；对状态使用显式 `WHEN 3 THEN '已缴清' ELSE '未知'`；必要时合并查询或加缓存。

### S4-3 DTO 与实体混用，前后端重复 CRUD 代码较多

- 文件：`backend/src/main/java/com/campus/**/controller/*.java` 多处直接接收实体；`frontend/src/views/**/*.vue` 的筛选、分页、弹窗逻辑高度重复。
- 问题：实体直接作为请求体导致 mass assignment（可传 `id`、`deleted`、`createBy`、`version` 等）；每个页面重复实现查询/重置/分页/删除确认。
- 修复建议：后端引入请求 DTO 和统一校验；前端抽离 `useTable`、`useConfirm`、`useCrudDialog` 等组合式函数，统一错误处理和分页行为。

### S4-4 退课、删除住宿记录使用硬删除，缺少审计和历史

- 文件：
  - `backend/src/main/java/com/campus/academic/controller/EnrollmentController.java:50-55`
  - `backend/src/main/java/com/campus/dorm/controller/DormController.java:138-143`
  - `backend/src/main/resources/db/schema.sql:212-226、289-304`
- 问题：`edu_enrollment`、`dorm_assignment` 没有 `deleted` 字段，退课/删除住宿直接物理删除；成绩单、住宿历史无法追溯。
- 修复建议：增加状态字段或归档表，退课/退宿保留历史；删除操作记录操作人、时间和原因。

### S4-5 下拉选项硬编码 `LIMIT`，数据量大时不可选

- 文件：
  - `backend/src/main/java/com/campus/hr/mapper/HrTeacherMapper.java:56`
  - `backend/src/main/java/com/campus/academic/mapper/EduOfferingMapper.java:58`
  - `backend/src/main/java/com/campus/dorm/mapper/DormRoomMapper.java:53`
  - `backend/src/main/java/com/campus/student/mapper/StuStudentMapper.java:62`
- 问题：教师 20、开课 30、房间 50、学生 20 条硬上限；前端房间下拉是“一次性加载当前楼栋全部房间”，没有远程搜索，超过 50 间房后无法选择剩余房间。
- 修复建议：下拉改为服务端远程搜索 + 分页；返回“是否还有更多”标志，避免无提示截断。

### S4-6 异常可观测性不足

- 文件：
  - `backend/src/main/java/com/campus/security/AuthInterceptor.java:45-57`
  - `frontend/src/stores/auth.ts:57-62`
  - `frontend/src/router/index.ts:91-94`
- 问题：JWT 解析失败统一返回 401，不记录日志；前端 `catch` 空块和路由兜底没有错误上报。线上难以区分“token 错误”“密钥错误”“用户状态异常”。
- 修复建议：对异常分类记录 warn/info 日志并带请求 ID；前端接入统一错误上报，避免静默吞异常。

## 六、接口与权限一致性核对

### 已确认一致的部分

- 所有控制器统一使用 `/api/v1` 前缀；响应统一为 `{ code, message, data }`，分页统一为 `{ records, total, page, size }`。
- 所有 POST/PUT/DELETE 写接口均已添加 `@RequirePermission`，权限码与 `data.sql` 菜单权限点基本对应。
- 自定义 SQL 均使用 `#{}` 参数绑定，未发现 SQL 拼接注入。
- 密码使用 BCrypt 存储；前端页面未发现显式 `any`、`@ts-ignore` 或 `console.*` 泛滥，严格类型检查可通过。
- 主要列表均已分页，前端 `v-perm` 能正确隐藏无权限按钮。

### 需要对齐的部分

- 读接口权限码（`*:list`、`dorm:view`、`dashboard:view`）未在后端使用，见 S1-2。
- 缴费使用 `finance:bill:edit`，没有独立 `finance:bill:pay` 权限，无法把“改账单”和“登记缴费”分开授权，建议拆分为独立权限码。
- 菜单 `student/OrgStructure` 无对应前端组件，见 S3-9。
- 前端 `PageResult` 类型与后端字段不一致，见 S3-8。

## 七、优先修复清单

| 优先级 | 问题 | 建议完成标准 |
| --- | --- | --- |
| P0 | S1-1 刷新掉登录 | 刷新任意页面后仍保持登录，localStorage 不再出现 `"undefined"`，有自动化回归 |
| P0 | S1-2 读接口越权 | 所有 GET 接口默认鉴权；无权限账号调用返回 403；成绩单只能本人或管理员查看 |
| P0 | S2-1/S2-2/S2-3 并发超卖、缴费、住宿 | 并发压测下选课不超容量、缴费金额准确、房间不超员；有事务/行锁/原子更新 |
| P0 | S2-5 角色提权/重置管理员密码 | 非超管无法分配超管角色、无法重置/停用内置管理员；补充授权测试 |
| P1 | S2-4 乐观锁失效 | 所有更新检查受影响行数，冲突返回 409；Org 更新不再直接 `updateById` |
| P1 | S2-6 JWT 密钥与失效 | 密钥外部化、支持吊销/短 TTL；停用用户旧 token 立即失效 |
| P1 | S2-7 菜单循环 | 服务端阻止父子循环和不存在父节点；菜单树不丢失 |
| P1 | S2-8/S2-9 引用完整性、成绩截断 | 关键关联校验存在；成绩名单不再静默截断，支持全量录入 |
| P2 | S3-1/S3-2/S3-3/S3-4/S3-5 | 关联删除过滤、字段清空、房间/退宿边界、成绩清空、账单唯一约束修复 |
| P2 | S3-6/S3-7/S3-8/S3-9/S3-10/S3-11 | DTO 校验、Promise 处理、类型收口、菜单页面、CORS 白名单、密码策略 |
| P3 | S4-1 至 S4-6 | 索引优化、Dashboard 口径、DTO/前端复用、历史归档、下拉搜索、可观测性 |

## 八、评审结论

当前代码的功能主链路完整，接口风格统一，写接口权限标注和 SQL 参数化做得较好；但**登录刷新、读接口授权、并发写入**三类问题会直接影响系统可用性、数据正确性和安全性。建议按 P0 清单先完成修复并补充并发/越权/刷新回归测试，再进行 T4 复核。
