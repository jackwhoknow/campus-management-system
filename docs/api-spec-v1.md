# 校园管理系统 — 接口规范（v1，字段级）

| 项 | 内容 |
|---|---|
| 文档版本 | V1.0 |
| 依据 | [architecture-v2.md](architecture-v2.md) 第 3.4（分层职责）、3.8（协作流水线）、9.3（移动端契约）、11.5（契约约定） |
| 读者 | 前端开发（按此写页面与 mock）、后端开发（按此写 Controller/DTO/VO）、测试（按此写用例） |
| 状态 | 评审稿；**评审通过后即为契约，变更须走第 6 章流程** |
| Base URL | `https://{host}/api/v1`（开放接口为 `/open-api/v1`，移动端聚合为 `/api/v1/m`） |

---

## 1. 通用约定

### 1.1 请求头

| 头 | 必填 | 说明 |
|---|---|---|
| `Authorization: Bearer {accessToken}` | 除登录/刷新/开放接口外必填 | access 有效期 30 分钟 |
| `X-Campus-Code` | 否 | 目标校区编码（`BJ/HF/XA/CD/HZ/NC`）；缺省用 token 内校区；越界返回 403 |
| `X-Request-Id` | 否（前端建议必传） | 前端生成的 UUID，用于全链路追踪；后端回写同值响应头 |
| `Idempotency-Key` | 写接口必填 | 前端生成，同一业务动作复用同一个键；有效期 10 分钟 |
| `Content-Type` | 是（有 body 时） | `application/json;charset=UTF-8` |
| `X-App-Version` / `X-OS` / `X-Device-Id` | 移动端必填 | 强更判定与统计；PC 端可不传 |

### 1.2 统一响应

```json
{ "code": 0, "message": "ok", "data": { } }
```

| 字段 | 类型 | 说明 |
|---|---|---|
| `code` | int | **0 = 成功**；非 0 为业务错误码（见 1.5），与 HTTP 状态码配合使用 |
| `message` | string | 面向用户的可读信息；5xx 不返回内部细节 |
| `data` | any | 业务数据；无返回时为 `null` |

分页响应 `data`：

```json
{ "records": [], "total": 0, "page": 1, "size": 20 }
```

| 字段 | 类型 | 说明 |
|---|---|---|
| `records` | array | 当前页数据，**无数据返回 `[]`，不返回 `null`** |
| `total` | long | 总条数 |
| `page` | int | 当前页，从 1 起 |
| `size` | int | 每页条数，**上限 200**，超出按 200 处理 |

### 1.3 分页、排序、时间与金额

| 项 | 约定 |
|---|---|
| 分页参数 | `page`（默认 1）、`size`（默认 20，最大 200） |
| 排序 | `sort=field,asc|desc`，仅允许服务端白名单字段，非法字段忽略 |
| 时间 | `yyyy-MM-dd HH:mm:ss`（Asia/Shanghai），不做时区转换 |
| 日期 | `yyyy-MM-dd` |
| 金额 | `decimal(10,2)` 的**字符串**（如 `"1200.00"`），禁止用浮点；分单位字段以 `...Cents` 命名并返回整数 |
| 枚举 | 返回 `value` 码值；需要展示文案时接口同时返回 `{value,label}` 或由字典接口下发 |
| 空值 | 字符串空为 `""`（不返回 `null`）；对象字段可缺省，前端必须容错 |
| ID | 统一 `long`，前端用 `string` 承载避免精度丢失 |

### 1.4 HTTP 状态与业务码的对应

| HTTP | 场景 | 典型 `code` |
|---|---|---|
| 200 | 成功（含幂等重复返回首次结果） | 0 |
| 400 | 参数缺失/格式错误/金额不一致 | 1001 |
| 401 | 未登录、token 过期、`token_version` 失效 | 2001 / 2002 |
| 403 | 无权限、跨校区、跨人访问 | 3001 / 3002 / 3003 |
| 404 | 资源不存在 | 4001 |
| 409 | 业务冲突：名额已满、重复选课、票据失效、正在支付 | 5001–5004 |
| 422 | 业务规则不满足（如未缴费不可退课） | 6001 |
| 426 | 客户端版本过低，需强制升级 | 7001 |
| 429 | 限流 | 8001 |
| 503 | 依赖不可用（主库/中心库/降级中） | 9001 / 9002 |

### 1.5 业务错误码总表

| code | HTTP | 含义 | 前端处理 |
|---|---|---|---|
| 0 | 200 | 成功 | 正常渲染 |
| 1001 | 400 | 参数校验失败 | 定位到字段提示 |
| 1002 | 400 | 请求体格式错误 | 提示重试，记录日志 |
| 2001 | 401 | 未登录或登录失效 | 清 token，跳登录 |
| 2002 | 401 | 账号被停用/密码已变更 | 跳登录并提示原因 |
| 3001 | 403 | 无该操作权限 | 提示"无权限"，不上报 5xx |
| 3002 | 403 | 校区不在任职/就读范围 | 提示并刷新校区列表 |
| 3003 | 403 | 数据越权（访问他人数据） | 提示"无权访问"，同时触发审计 |
| 4001 | 404 | 资源不存在或已删除 | 空态页 |
| 4002 | 404 | 校区不存在/已停用 | 回主校区 |
| 5001 | 409 | 名额已满 | 提示"名额已满"，刷新剩余名额 |
| 5002 | 409 | 已选过该课程 | 提示并刷新列表 |
| 5003 | 409 | 排队票据无效或已过期 | 重新排队 |
| 5004 | 409 | 账单正在支付中 | 禁止重复点击，轮询状态 |
| 5005 | 200 | 幂等命中（返回首次结果，仅日志标记） | 按成功处理 |
| 6001 | 422 | 业务规则不满足 | 展示后端 `message` |
| 7001 | 426 | 客户端版本过低 | 全屏强更（仅放行 `/m/config`） |
| 8001 | 429 | 触发限流 | 提示稍后重试，展示冷却时间 |
| 9001 | 503 | 主库不可用（只读降级中） | 提示"暂不可提交" |
| 9002 | 503 | 中心库不可用（登录/权限变更） | 提示稍后重试 |
| 9999 | 500 | 未预期异常 | 提示"系统繁忙"，展示 `X-Request-Id` 便于排查 |

### 1.6 幂等约定

| 项 | 规定 |
|---|---|
| 适用范围 | 所有写接口（POST/PUT/DELETE），尤其选课、缴费、批量导入 |
| 键格式 | 前端生成 UUID，**同一次用户动作复用同一个键**；重试时必须带同一个键 |
| 服务端行为 | 命中已存在的键 → 返回首次结果（HTTP 200 + 首次的 `code`/`data`，响应头 `Idempotent-Replay: true`） |
| 有效期 | 10 分钟 |
| 冲突 | 同键不同请求体 → 400（`code=1001`），防止误用 |

### 1.7 限流与超时

| 维度 | 阈值 | 超限 |
|---|---|---|
| 单用户选课/退课 | 5 次/分钟 | 429 + `message` 含剩余冷却秒数 |
| 单用户缴费 | 10 次/分钟 | 429 |
| 单 IP 登录 | 5 次/分钟；连续失败 10 次锁定 15 分钟 | 429 / 423 |
| 单接口（选课入口） | 全站 40,000 QPS | 429 `code=8001` |
| 开放接口 | 10 QPS / app-key | 429 + `Retry-After` |

前端超时建议：普通请求 15 s；导出/报表 60 s；写请求不做自动重试（依赖幂等键手动重试）。

---

## 2. 接口清单总览

> 权限码格式 `模块:资源:动作`；`—` 表示登录即可（无额外权限）。

| # | 模块 | 方法 | 路径 | 权限码 | 说明 |
|---|---|---|---|---|---|
| 1 | 认证 | POST | `/auth/login` | 公开 | 登录，返回双 token |
| 2 | 认证 | POST | `/auth/refresh` | 公开（refresh） | 刷新 access（一次性轮换） |
| 3 | 认证 | POST | `/auth/logout` | — | 登出，递增 token_version |
| 4 | 认证 | GET | `/auth/me` | — | 当前用户、权限码、校区列表 |
| 5 | 认证 | POST | `/auth/switch-campus` | — | 切换校区，返回新 token |
| 6 | 认证 | POST | `/auth/password` | — | 修改密码（首次登录强制） |
| 7 | 校区 | GET | `/campuses` | `system:campus:view` | 校区列表（含健康摘要） |
| 8 | 校区 | POST | `/campuses` | `system:campus:create` | 新增校区 |
| 9 | 校区 | PUT | `/campuses/{id}` | `system:campus:update` | 编辑校区（密码不回显） |
| 10 | 校区 | DELETE | `/campuses/{id}` | `system:campus:delete` | 停用（逻辑删除，保留数据） |
| 11 | 校区 | POST | `/campuses/test` | `system:campus:test` | 测试连接 |
| 12 | 校区 | PUT | `/campuses/{id}/maintenance` | `system:campus:maintenance` | 维护模式（正常/只读/维护中） |
| 13 | 校区 | GET | `/campuses/{id}/health` | `system:campus:view` | 健康详情与最近错误 |
| 14 | 系统 | GET | `/system/users` | `system:user:view` | 用户分页查询 |
| 15 | 系统 | POST | `/system/users` | `system:user:create` | 新增用户 |
| 16 | 系统 | PUT | `/system/users/{id}` | `system:user:update` | 编辑用户与校区映射 |
| 17 | 系统 | PUT | `/system/users/{id}/status` | `system:user:update` | 启停用（递增 token_version） |
| 18 | 系统 | PUT | `/system/users/{id}/reset-password` | `system:user:reset` | 重置密码，下次登录强改 |
| 19 | 系统 | GET | `/system/roles` | `system:role:view` | 角色列表 |
| 20 | 系统 | PUT | `/system/roles/{id}/menus` | `system:role:grant` | 授菜单与数据范围 |
| 21 | 系统 | GET | `/system/menus/tree` | — | 当前用户菜单树 |
| 22 | 系统 | GET | `/system/dicts/{type}` | — | 字典项 |
| 23 | 系统 | GET | `/system/audits` | `system:audit:view` | 审计查询 |
| 24 | 教务 | GET | `/academic/courses` | `academic:course:view` | 课程分页 |
| 25 | 教务 | POST | `/academic/courses` | `academic:course:create` | 新增课程 |
| 26 | 教务 | GET | `/academic/offerings` | `academic:offering:view` | 开课列表（含名额） |
| 27 | 教务 | POST | `/academic/offerings` | `academic:offering:create` | 开课 |
| 28 | 教务 | GET | `/academic/offerings/{id}` | `academic:offering:view` | 开课详情 |
| 29 | 教务 | GET | `/academic/offerings/{id}/enrollments` | `academic:offering:view` | 选课名单 |
| 30 | 选课 | POST | `/enrollments` | — | 选课（原子扣减 + 幂等） |
| 31 | 选课 | DELETE | `/enrollments/{id}` | — | 退课 |
| 32 | 选课 | POST | `/queue/enroll/{offeringId}/join` | — | 领取排队票据 |
| 33 | 选课 | GET | `/queue/enroll/ticket/{ticketId}` | — | 查询票据状态 |
| 34 | 教务 | GET | `/academic/grades` | `academic:grade:view` | 成绩查询（教师限本人教学班） |
| 35 | 教务 | POST | `/academic/grades/batch` | `academic:grade:edit` | 批量录入成绩 |
| 36 | 学籍 | GET | `/students` | `student:view` | 学生档案分页 |
| 37 | 学籍 | POST | `/students` | `student:create` | 新建档案（绑定账号） |
| 38 | 学籍 | GET | `/students/{id}` | `student:view` | 档案详情 |
| 39 | 宿舍 | POST | `/dorm/assignments` | `dorm:assign` | 分配床位 |
| 40 | 宿舍 | DELETE | `/dorm/assignments/{id}` | `dorm:assign` | 退宿 |
| 41 | 收费 | GET | `/finance/bills` | `finance:bill:view` | 账单分页 |
| 42 | 收费 | POST | `/finance/bills/{id}/pay` | — | 缴费（幂等） |
| 43 | 门户 | GET | `/my/profile` | — | 个人信息 |
| 44 | 门户 | GET | `/my/schedule` | — | 我的课表 |
| 45 | 门户 | GET | `/my/grades` | — | 我的成绩 |
| 46 | 门户 | GET | `/my/bills` | — | 我的账单 |
| 47 | 集成 | PUT | `/integration/configs/{code}` | `system:integration:update` | 外部系统配置 |
| 48 | 开放 | GET | `/open-api/v1/finance/bills` | app-key | 财务只读：账单 |
| 49 | 开放 | GET | `/open-api/v1/finance/bills/summary` | app-key | 财务只读：汇总 |
| 50 | 移动 | GET | `/m/config` | 公开 | 强更门槛、灰度、公告 |
| 51 | 移动 | GET | `/m/home` | — | 首页聚合（4 模块 1 次） |
| 52 | 移动 | POST | `/m/devices` | — | 上报设备与推送令牌 |

---

## 3. 核心接口详解

> 未在此展开的接口按第 2 章清单与本章同名接口的字段风格实现，落库字段见 [data-design-v2.md](data-design-v2.md)。**所有写接口必须带 `Idempotency-Key`。**

### 3.1 POST /auth/login

| 请求字段 | 类型 | 必填 | 说明 |
|---|---|---|---|
| `username` | string(50) | 是 | 学号 / 工号（租户内唯一） |
| `password` | string(64) | 是 | 明文传输仅在 HTTPS 下允许 |
| `campusCode` | string(20) | 否 | 指定登录校区；缺省用账号主校区 |
| `captchaKey` / `captchaCode` | string | 条件 | 连续失败 3 次后必填 |

| 响应字段 | 类型 | 说明 |
|---|---|---|
| `accessToken` | string | 30 分钟有效 |
| `refreshToken` | string | 7 天滑动，**一次性轮换** |
| `expiresIn` | int | access 剩余秒数 |
| `needChangePwd` | boolean | 首次登录或重置后为 true，前端强制跳改密 |
| `user` | object | `{id, username, realName, subjectType, campusCode, dataScope}` |
| `campuses` | array | 可访问校区 `[{code,name,isPrimary}]` |
| `permissions` | array<string> | 权限码列表（仅用于首屏渲染，权威以服务端为准） |
| `menus` | array | 菜单树（动态路由用） |

```json
{ "code": 0, "message": "ok", "data": {
  "accessToken": "eyJ...", "refreshToken": "eyJ...", "expiresIn": 1800,
  "needChangePwd": false,
  "user": { "id": "1001", "username": "20230001", "realName": "张三",
            "subjectType": "STUDENT", "campusCode": "BJ", "dataScope": "SELF" },
  "campuses": [{ "code": "BJ", "name": "北京校区", "isPrimary": true }],
  "permissions": ["portal:schedule:view"], "menus": [] } }
```

错误：2001 账号或密码错误（不区分哪个错）、2002 账号停用、4002 校区停用、429 限流、423 锁定。

### 3.2 POST /auth/refresh

| 请求字段 | 类型 | 必填 | 说明 |
|---|---|---|---|
| `refreshToken` | string | 是 | 旧 refresh；**刷新后立即失效** |

响应同 3.1 的 token 部分。错误：2001 refresh 无效或已被使用（重复使用视为泄露，该设备全部令牌失效）。

### 3.3 GET /auth/me

响应 `data`：同 3.1 的 `user` + `campuses` + `permissions` + `menus` + `tokenExpireAt`。用于刷新页面后恢复登录态与动态路由。

### 3.4 POST /auth/switch-campus

| 请求字段 | 类型 | 必填 | 说明 |
|---|---|---|---|
| `campusCode` | string(20) | 是 | 目标校区，必须在账号映射内（`data_scope=ALL` 不受限） |

响应：新的 `accessToken / refreshToken` + `campusCode`。错误：3002 无该校区任职/就读关系；4002 校区停用；403 校区维护中（mode=2）。

### 3.5 GET /campuses

| 查询参数 | 类型 | 必填 | 说明 |
|---|---|---|---|
| `keyword` | string | 否 | 编码或名称模糊 |
| `status` | int | 否 | 0 停用 / 1 启用 |
| `page` / `size` | int | 否 | 分页 |

| 响应字段 | 类型 | 说明 |
|---|---|---|
| `id` | long | 校区 ID |
| `code` / `name` / `region` | string | 编码/名称/城市 |
| `isMain` | boolean | 是否主校区 |
| `dbType` | string | `MYSQL` / `SQLSERVER` |
| `dbHost` / `dbPort` / `dbName` | string/int | 连接信息（**不返回账号口令**） |
| `status` | int | 0 停用 / 1 启用 |
| `maintenanceMode` | int | 0 正常 / 1 只读 / 2 维护中 |
| `schemaVersion` | string | 结构版本，用于版本漂移看板 |
| `health` | object | `{status, latencyMs, checkTime, errorMsg}` |

### 3.6 POST /campuses

| 请求字段 | 类型 | 必填 | 说明 |
|---|---|---|---|
| `code` | string(20) | 是 | 大写字母，创建后不可改 |
| `name` | string(50) | 是 | |
| `region` | string(50) | 否 | |
| `isMain` | boolean | 否 | 仅允许一个主校区 |
| `dbType` | enum | 是 | `MYSQL` / `SQLSERVER` |
| `dbHost` / `dbPort` / `dbName` | string/int | 是 | 端口默认 3306 / 1433 |
| `dbUsername` | string(50) | 是 | |
| `dbPassword` | string | 是 | **只写不读**；服务端 AES-GCM 加密存储，回显为掩码 |
| `poolMin` / `poolMax` | int | 否 | 默认 2 / 16 |
| `connectTimeoutMs` | int | 否 | 默认 3000 |

响应：`{id, code}`。错误：1001 编码重复或格式非法、4002 主校区冲突。

### 3.7 POST /campuses/test

| 请求字段 | 类型 | 必填 | 说明 |
|---|---|---|---|
| `dbType` / `dbHost` / `dbPort` / `dbName` / `dbUsername` | — | 是 | 与新增一致 |
| `dbPassword` | string | 条件 | 编辑场景可传空，表示沿用已存口令 |

| 响应字段 | 类型 | 说明 |
|---|---|---|
| `success` | boolean | 是否连通 |
| `costMs` | int | 耗时 |
| `dbVersion` | string | 数据库版本 |
| `errorMsg` | string | 失败原因（**不返回堆栈**） |

### 3.8 PUT /campuses/{id}/maintenance

| 请求字段 | 类型 | 必填 | 说明 |
|---|---|---|---|
| `mode` | int | 是 | 0 正常 / 1 只读 / 2 维护中 |
| `remark` | string(200) | 否 | 展示给用户的说明 |

响应：`{id, mode, effectiveAt}`。只读模式下该校区所有写接口返回 409（`code=6001`），读接口正常；维护中模式下该校区全部请求返回 403（仅超管可进）。

### 3.9 GET /academic/offerings

| 查询参数 | 类型 | 必填 | 说明 |
|---|---|---|---|
| `semester` | string(30) | 是 | 如 `2026-2027-1` |
| `keyword` | string | 否 | 课程名/课程号/教师名 |
| `teacherId` | long | 否 | 教师筛选（教师端自动带本人） |
| `onlyAvailable` | boolean | 否 | 仅看有名额 |
| `page` / `size` | int | 否 | 分页 |

| 响应字段 | 类型 | 说明 |
|---|---|---|
| `id` | long | 开课 ID |
| `courseCode` / `courseName` | string | 课程号/名称 |
| `teacherName` | string | 授课教师 |
| `credits` | decimal | 学分 |
| `capacity` / `enrolled` / `remaining` | int | 容量/已选/剩余（`remaining` 为扣减后的权威值） |
| `enrollStartTime` / `enrollEndTime` | datetime | 选课窗口 |
| `enrolled` | boolean | 当前用户是否已选 |
| `queueEnabled` | boolean | 是否启用排队 |

### 3.10 POST /enrollments（选课）

| 请求字段 | 类型 | 必填 | 说明 |
|---|---|---|---|
| `offeringId` | long | 是 | 开课 ID |
| `ticketId` | string | 条件 | 排队开启时必填，且状态为 `ADMITTED` |

| 响应字段 | 类型 | 说明 |
|---|---|---|
| `id` | long | 选课记录 ID |
| `offeringId` | long | |
| `remaining` | int | 扣减后剩余名额（前端直接刷新，不必二次查询） |
| `enrolledAt` | datetime | |

错误：5001 名额已满、5002 已选过、5003 票据无效、409 校区只读、403 校区维护中、429 限流。
语义：命中幂等键返回首次结果（HTTP 200）；唯一索引冲突回滚，不会漏名额（架构 7.2）。

### 3.11 DELETE /enrollments/{id}

响应：`{id, remaining}`。错误：4001 记录不存在、422 已过退课截止时间、422 成绩已录入。

### 3.12 排队接口

**POST /queue/enroll/{offeringId}/join**

| 请求字段 | 类型 | 必填 | 说明 |
|---|---|---|---|
| 无（用户取自 token） | — | — | 同一用户同一开课重复 join 返回同一票据 |

响应：`{ticketId, position, estimatedWaitSeconds, status}`

**GET /queue/enroll/ticket/{ticketId}**

| 响应字段 | 类型 | 说明 |
|---|---|---|
| `status` | enum | `WAITING` / `ADMITTED` / `CONSUMED` / `EXPIRED` |
| `position` | int | 前面还有多少人（`WAITING` 时有效） |
| `expireAt` | datetime | 票据过期时间（`ADMITTED` 后 30 s） |

前端轮询间隔 2 s；`ADMITTED` 立即调 3.10；`EXPIRED` 重新 join。

### 3.13 POST /academic/grades/batch

| 请求字段 | 类型 | 必填 | 说明 |
|---|---|---|---|
| `offeringId` | long | 是 | 教学班；服务端校验教师归属 |
| `items` | array | 是 | 最多 200 条 |
| `items[].enrollmentId` | long | 是 | 选课记录 ID |
| `items[].score` | decimal(5,2) | 是 | 0–100 |
| `items[].remark` | string(100) | 否 | |

响应：`{successCount, failCount, failures:[{enrollmentId, reason}]}`。错误：3003 非本人教学班、422 超出分数范围。

### 3.14 GET /my/schedule

| 查询参数 | 类型 | 必填 | 说明 |
|---|---|---|---|
| `semester` | string(30) | 否 | 缺省当前学期 |

| 响应字段 | 类型 | 说明 |
|---|---|---|
| `semester` | string | |
| `updatedAt` | datetime | 用于前端判断缓存是否新鲜 |
| `items` | array | `[{offeringId, courseName, teacherName, weekday, startSection, endSection, startTime, endTime, location}]` |

支持 `ETag`：未变更返回 304。

### 3.15 GET /my/bills 与 POST /finance/bills/{id}/pay

**GET /my/bills**

| 响应字段 | 类型 | 说明 |
|---|---|---|
| `items[].id` | long | 账单 ID |
| `items[].semester` | string | 学期 |
| `items[].feeType` | string | 费用类型（字典码） |
| `items[].amount` | string | 应收 |
| `items[].paidAmount` | string | 已缴 |
| `items[].status` | int | 0 未缴 / 1 缴费中 / 2 已缴 / 3 减免 |
| `dataAsOf` | datetime | 数据截止时间（跨校汇总时使用） |

**POST /finance/bills/{id}/pay**

| 请求字段 | 类型 | 必填 | 说明 |
|---|---|---|---|
| `amount` | string | 是 | 与账单应收比对，不一致 400 |
| `channel` | string(20) | 是 | 支付渠道码 |
| `clientNonce` | string(64) | 是 | 参与幂等键计算 |

响应：`{paymentNo, status, payUrl?, expireAt}`。错误：5004 正在支付中、422 已缴清、400 金额不一致。

### 3.16 GET /open-api/v1/finance/bills（只读）

| 请求头 | 说明 |
|---|---|
| `X-App-Key` / `X-Timestamp` / `X-Nonce` / `X-Sign` | HMAC-SHA256（时间戳 + nonce + body 摘要）；偏移 > 5 分钟拒绝 |

| 查询参数 | 类型 | 必填 | 说明 |
|---|---|---|---|
| `campusCode` | string(20) | 否 | 不传返回全部校区 |
| `semester` | string(30) | 否 | |
| `status` | int | 否 | |
| `page` / `size` | int | 否 | `size` 上限 200 |

响应：`{records, total, page, size, dataAsOf}`；字段为白名单（学号、姓名脱敏、金额、状态），**不返回手机号与身份证**。仅允许 GET，其他方法 405。

### 3.17 GET /m/config（公开）

| 响应字段 | 类型 | 说明 |
|---|---|---|
| `minSupportedCode` | int | 低于此版本号返回 426 |
| `latestVersion` | object | `{code, name, force, downloadUrl, releaseNote}` |
| `gray` | object | `{enabled, ratio, campusCodes}` |
| `announcements` | array | 公告（标题 + 链接） |
| `features` | object | 功能开关（如 `queueEnabled`） |
| `serverTime` | datetime | 校正客户端时间 |

### 3.18 GET /m/home（聚合）

一次返回：`{profile, schedule:{today:[],updatedAt}, bills:{unpaidCount,unpaidAmount,items:[]}, notices:{unread,items:[]}, grades:{latest:[]}}`，总 payload ≤ 60 KB；支持 `ETag`。

---

## 4. 公共 DTO

| DTO | 字段 | 说明 |
|---|---|---|
| `PageQuery` | `page, size, sort, keyword` | 所有分页接口继承 |
| `PageResult<T>` | `records, total, page, size` | 固定结构，**不得变更** |
| `OptionVO` | `value, label` | 下拉选项 |
| `CampusOption` | `code, name, isPrimary` | 校区切换 |
| `AuditInfo` | `createTime, createBy, updateTime, updateBy` | 列表可选返回；**不返回 `deleted`/`tenantId`/`version`** |

---

## 5. 前端实现约定（接口相关）

| 项 | 约定 |
|---|---|
| 请求封装 | 统一 `request.ts`：注入 token、`X-Request-Id`、`X-Campus-Code`；401 自动尝试一次 refresh，失败跳登录 |
| 错误映射 | 按 `code` 查 1.5 表；未知码展示 `message` + `X-Request-Id` |
| Mock | 以本文示例为唯一来源；禁止手改返回值"调通"（架构 3.8） |
| 重复提交 | 写按钮 loading + 同一 `Idempotency-Key` 复用 |
| 分页 | 保持筛选条件与页码；返回 `total` 为 0 时展示空态而非报错 |
| 权限 | 按钮显隐用 `permissions`；**不把它当安全边界** |

## 6. 变更与维护

| 规则 | 说明 |
|---|---|
| R1 | 本文是契约唯一来源；口头/群里定的字段一律无效 |
| R2 | 只增不删：新增字段直接加；删字段先标废弃并保留 ≥ 2 个版本 |
| R3 | 破坏性变更升 `/v2`，`/v1` 并行 ≥ 2 个版本 |
| R4 | 每次变更在文末追加变更记录（日期、接口、变更内容、影响端） |
| R5 | 接口评审 30 分钟，结论写回本文；未写回视为未评审 |
| R6 | 上线前用本文做一次"契约回归"：逐接口对照字段与错误码 |

### 变更记录

| 日期 | 接口 | 变更 | 影响端 |
|---|---|---|---|
| 2026-12-16 | 全文 | 建立 V1.0：通用约定、错误码、52 个接口清单、18 个核心接口字段级定义 | 前端/后端/测试 |

---

**文档结束**。下一步：① 评审第 2 章清单是否覆盖 M1 范围；② 补 `/system/*`、`/dorm/*`、`/students/*` 的字段级定义（按本章模板）；③ 将本文接入前端 mock 生成与后端契约测试。

