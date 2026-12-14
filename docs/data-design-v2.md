# 校园管理系统 — 数据设计 V2（中心库 + 校区库）

| 项 | 内容 |
|---|---|
| 文档版本 | V2.2 |
| 状态 | 设计定稿（待评审） |
| 依据 | [architecture-v2.md](architecture-v2.md) 第 3、4 章 |
| 基础脚本 | [schema.sql](../backend/src/main/resources/db/schema.sql)、[data.sql](../backend/src/main/resources/db/data.sql) |
| 数据库 | MySQL 8.0（utf8mb4）；demo 使用 H2 MySQL 模式 |

> 修订记录：V2.1 新增 `sys_user_campus`（统一账号 × 多校区映射），支持教师跨校区授课与全校学生统一账号；明确财务数据只读约束。V2.2 支持 MySQL 8.0 与 SQL Server 2022 异构校区库，补充类型映射、方言规范与结构版本管理。

---

## 1. 设计原则

1. **物理分库**：中心库存平台元数据，校区库存业务数据；校区之间互不可见。
2. **不做跨库外键、不做跨库事务**：引用完整性由应用层校验，删除前做引用检查。
3. **保留审计与乐观锁**：沿用 `BaseEntity / LogicEntity` 约定（`create_time/update_time/create_by/update_by/version/deleted`）。
4. **逻辑删除只用于主数据**：`sys_* / org_* / stu_student / edu_course / edu_offering / hr_teacher / dorm_building / dorm_room / fin_bill`；交易表 `edu_enrollment / dorm_assignment` 物理删除。
5. **V1 只在中心库新增表**；校区库只做少量字段与索引增强，避免大规模改造。
6. **敏感字段加密**：数据库口令、集成密钥使用 AES-256-GCM，密文入库。
7. **方言可移植**：所有表结构、字段类型、SQL 必须在 MySQL 8.0 与 SQL Server 2022 上等价可用；禁止厂商专属类型与函数。

---

## 2. 数据库拓扑

| 库 | 实例 | 命名 | 数据库类型 | 内容 |
|---|---|---|---|---|
| 中心库 | 1 个实例 | `campus_platform` | MySQL 8.0（固定） | 账号、RBAC、校区、集成、Outbox、审计、跨校汇总（M2） |
| 主校区库 | 1 个实例 | `campus_bj` | MySQL 8.0 | 北京校区业务数据 |
| 分校库 ×5 | 各 1 个实例 | `campus_hf / campus_xa / campus_cd / campus_hz / campus_nc` | MySQL 8.0 或 SQL Server 2022（按校区配置） | 各分校业务数据（M2 接入） |
| 缓存 | Redis | — | — | 缓存、限流、排队、锁、Stream |

字符集与排序规则：

- MySQL：`utf8mb4` + `utf8mb4_0900_ai_ci`，InnoDB。
- SQL Server：`nvarchar` 存储中文，默认排序规则 `Chinese_PRC_CI_AS` 或校方现有 CI 规则；日期统一 `datetime2(3)`。
- 时区统一 `Asia/Shanghai`，由应用写入时间，禁止依赖数据库时区转换。

---

## 3. 中心库设计

### 3.1 存量表变更

#### 3.1.1 `sys_user`（账号主体）

新增字段：

| 字段 | 类型 | 允许空 | 默认 | 说明 |
|---|---|---|---|---|
| `campus_id` | BIGINT | 否 | 1 | **主校区** ID，关联 `sys_campus.id`（应用层校验） |
| `subject_type` | VARCHAR(10) | 是 | NULL | 主校区绑定缓存：`STAFF`（教职工）/ `STUDENT`（学生） |
| `subject_id` | BIGINT | 是 | NULL | 主校区绑定缓存：对应校区库中 `hr_teacher.id` 或 `stu_student.id`；权威来源为 `sys_user_campus` |
| `need_change_pwd` | TINYINT | 否 | 0 | 1=首次登录需改密 |

索引：

```sql
ALTER TABLE sys_user ADD COLUMN campus_id BIGINT NOT NULL DEFAULT 1,
  ADD COLUMN subject_type VARCHAR(10) NULL,
  ADD COLUMN subject_id BIGINT NULL,
  ADD COLUMN need_change_pwd TINYINT NOT NULL DEFAULT 0;

CREATE INDEX idx_user_campus ON sys_user (campus_id);
CREATE UNIQUE INDEX uk_user_subject ON sys_user (campus_id, subject_type, subject_id);
```

> 教职工与学生共享 `sys_user`，`username` 全局唯一（学生用学号、教师用工号）。`sys_user` 上的 `subject_type/subject_id` 只表示主校区绑定，多校区任职/就读关系以 3.1.4 的 `sys_user_campus` 为准。

#### 3.1.2 `sys_role`（角色）

新增数据范围：

```sql
ALTER TABLE sys_role ADD COLUMN data_scope VARCHAR(10) NOT NULL DEFAULT 'CAMPUS';
```

| 值 | 含义 |
|---|---|
| `ALL` | 全部校区 |
| `CAMPUS` | 仅所属校区 |
| `SELF` | 仅本人数据 |

多角色取**最大范围**（ALL > CAMPUS > SELF）。

#### 3.1.3 `sys_menu`（菜单）

只做数据变更，不做结构变更：

- 新增“校区管理”菜单：`/system/campus` → `system/CampusList`，权限 `system:campus:view`。
- 新增校区切换按钮权限：`system:campus:switch`。
- 新增学生端菜单组（`/my`）：我的课表、我的成绩、我的账单、个人信息。
- 新增教师菜单：我的课程、成绩录入（可复用现有成绩页，增加教师维度过滤）。

#### 3.1.4 `sys_user_campus`（统一账号 × 多校区映射）

```sql
CREATE TABLE sys_user_campus (
  id BIGINT NOT NULL AUTO_INCREMENT,
  user_id BIGINT NOT NULL COMMENT '中心库账号 ID',
  campus_id BIGINT NOT NULL,
  subject_type VARCHAR(10) NOT NULL COMMENT 'STAFF/STUDENT',
  subject_id BIGINT COMMENT '该校区库中的 hr_teacher.id 或 stu_student.id',
  is_primary TINYINT NOT NULL DEFAULT 0 COMMENT '是否主校区绑定',
  status TINYINT NOT NULL DEFAULT 1 COMMENT '0停用/1启用',
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  create_by BIGINT,
  update_by BIGINT,
  version INT NOT NULL DEFAULT 0,
  deleted TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_user_campus (user_id, campus_id),
  KEY idx_campus_subject (campus_id, subject_type, subject_id),
  KEY idx_uc_campus (campus_id),
  KEY idx_uc_user (user_id)
);
```

使用约定：

| 主体 | 映射数量 | 说明 |
|---|---|---|
| 学生 | 通常 1 条 | 跨校区就读/交流时可多条，`is_primary` 标识主校区 |
| 教师 | ≥1 条 | 每个任职校区一条，对应本校区库独立的 `hr_teacher.id` |
| 管理员 | 0 条 | 走 `data_scope = ALL`，无需映射 |
| 停用账号 | 全部 `status = 0` | 与账号状态联动，登录与切换均拒绝 |

约束：同一账号在同一校区只能有一条映射（`uk_user_campus`）。同一校区的同一业务主体只能绑定一个账号，该唯一性**由应用层保证并每日巡检**，不建库级唯一索引：MySQL 唯一索引允许多个 NULL，而 SQL Server 唯一索引只允许一个 NULL，`subject_id` 可空时两者行为不一致，双厂商无法用同一条约束表达。

#### 3.1.5 关联表

`sys_user_role`、`sys_role_menu` 结构不变；新增角色后补充授权数据。

### 3.2 `sys_campus`（校区与数据源）

```sql
CREATE TABLE sys_campus (
  id BIGINT NOT NULL AUTO_INCREMENT,
  code VARCHAR(20) NOT NULL COMMENT '校区编码：BJ/HF/XA/CD/HZ/NC',
  name VARCHAR(50) NOT NULL COMMENT '校区名称',
  region VARCHAR(50) COMMENT '所在城市',
  is_main TINYINT NOT NULL DEFAULT 0 COMMENT '是否主校区',
  db_type VARCHAR(20) NOT NULL DEFAULT 'MYSQL' COMMENT 'MYSQL/SQLSERVER',
  db_schema VARCHAR(50) COMMENT 'SQL Server 默认 dbo，MySQL 为空',
  db_host VARCHAR(100) NOT NULL COMMENT '主库地址',
  db_port INT NOT NULL DEFAULT 3306,
  db_name VARCHAR(50) NOT NULL,
  db_username VARCHAR(50) NOT NULL,
  db_password_cipher VARCHAR(255) NOT NULL COMMENT 'AES-GCM 密文，格式 v1:base64',
  db_params VARCHAR(255) COMMENT '连接参数',
  pool_min INT NOT NULL DEFAULT 2,
  pool_max INT NOT NULL DEFAULT 16,
  connect_timeout_ms INT NOT NULL DEFAULT 3000,
  read_host VARCHAR(100) COMMENT '从库地址（M2）',
  read_port INT,
  read_username VARCHAR(50),
  read_password_cipher VARCHAR(255),
  status TINYINT NOT NULL DEFAULT 1 COMMENT '0停用/1启用',
  maintenance_mode TINYINT NOT NULL DEFAULT 0 COMMENT '0正常/1只读/2维护中',
  sort INT NOT NULL DEFAULT 0,
  remark VARCHAR(200),
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  create_by BIGINT,
  update_by BIGINT,
  version INT NOT NULL DEFAULT 0,
  deleted TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_campus_code (code)
);
```

初始化：`BJ`（北京，主校区）启用；其余 5 个校区 `status = 0` 占位，待提供地址后启用。

### 3.3 `sys_campus_health`（健康快照）

```sql
CREATE TABLE sys_campus_health (
  id BIGINT NOT NULL AUTO_INCREMENT,
  campus_id BIGINT NOT NULL,
  status VARCHAR(10) NOT NULL COMMENT 'UP/DEGRADED/DOWN',
  db_type VARCHAR(20) COMMENT 'MYSQL/SQLSERVER',
  db_version VARCHAR(100) COMMENT '数据库版本',
  schema_version VARCHAR(30) COMMENT '当前结构版本',
  latency_ms INT,
  pool_active INT,
  pool_idle INT,
  pool_max INT,
  error_msg VARCHAR(500),
  check_time DATETIME NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_health_campus (campus_id)
);
```

只保留最新快照（`uk_health_campus` 上做 upsert）；历史轨迹写日志，不落表，避免高频写入。

### 3.4 `sys_integration_config`（外部系统配置）

```sql
CREATE TABLE sys_integration_config (
  id BIGINT NOT NULL AUTO_INCREMENT,
  system_code VARCHAR(30) NOT NULL COMMENT 'LIBRARY/FINANCE/IDENTITY',
  system_name VARCHAR(50) NOT NULL,
  base_url VARCHAR(200) NOT NULL,
  app_id VARCHAR(64),
  secret_cipher VARCHAR(255) COMMENT 'AES-GCM 密文',
  timeout_ms INT NOT NULL DEFAULT 3000,
  retry_max INT NOT NULL DEFAULT 3,
  enabled TINYINT NOT NULL DEFAULT 1,
  remark VARCHAR(200),
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  create_by BIGINT,
  update_by BIGINT,
  version INT NOT NULL DEFAULT 0,
  deleted TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_integration_code (system_code)
);
```

### 3.5 `sys_outbox_event`（可靠事件）

```sql
CREATE TABLE sys_outbox_event (
  id BIGINT NOT NULL AUTO_INCREMENT,
  event_id VARCHAR(64) NOT NULL COMMENT '业务幂等键',
  system_code VARCHAR(30) NOT NULL COMMENT '目标系统',
  event_type VARCHAR(50) NOT NULL COMMENT 'STUDENT_CREATED/BORROW_REQUESTED/...',
  aggregate_type VARCHAR(30),
  aggregate_id BIGINT,
  payload JSON NOT NULL,
  status VARCHAR(10) NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/SENT/FAILED',
  retry_count INT NOT NULL DEFAULT 0,
  next_retry_time DATETIME,
  last_error VARCHAR(500),
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_outbox_event (event_id),
  KEY idx_outbox_status (status, next_retry_time)
);
```

投递策略：每 5 秒扫 200 条 `PENDING` 且 `next_retry_time <= NOW()`；指数退避 5s/30s/2min；超过 8 次置 `FAILED` 并告警（M2）。

### 3.6 `sys_audit_log`（审计）

```sql
CREATE TABLE sys_audit_log (
  id BIGINT NOT NULL AUTO_INCREMENT,
  campus_id BIGINT,
  user_id BIGINT,
  username VARCHAR(50),
  action VARCHAR(50) NOT NULL COMMENT 'LOGIN/SWITCH_CAMPUS/CAMPUS_CONFIG/OPEN_API/EXPORT',
  resource VARCHAR(100),
  resource_id VARCHAR(64),
  method VARCHAR(10),
  path VARCHAR(200),
  ip VARCHAR(64),
  result_code INT,
  cost_ms INT,
  detail VARCHAR(500),
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_audit_user_time (user_id, create_time),
  KEY idx_audit_action_time (action, create_time)
);
```

审计写入异步化（`@Async` 或批量队列），不得阻塞主流程；M2 可按月分表/分区。

### 3.7 跨校汇总表（M2，V1 只建表不写入）

```sql
CREATE TABLE rpt_student_finance (
  id BIGINT NOT NULL AUTO_INCREMENT,
  campus_id BIGINT NOT NULL,
  student_no VARCHAR(30) NOT NULL,
  student_name VARCHAR(50),
  semester VARCHAR(30),
  fee_type VARCHAR(20),
  amount DECIMAL(10,2),
  paid_amount DECIMAL(18,2),
  bill_status TINYINT,
  sync_time DATETIME NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_rpt_bill (campus_id, student_no, semester, fee_type),
  KEY idx_rpt_campus (campus_id)
);
```

同步方式：各校区库定时增量同步（按 `update_time` 水位），由中心库任务汇总；财务开放接口只读此表。**本设计不提供任何财务回写表、回写字段或写接口**，外部财务系统不能反向修改账单与缴费状态。

### 3.8 `sys_schema_version`（结构版本，中心库与每个校区库各一张）

```sql
CREATE TABLE sys_schema_version (
  id BIGINT NOT NULL AUTO_INCREMENT,
  db_scope VARCHAR(20) NOT NULL COMMENT 'PLATFORM/CAMPUS',
  db_type VARCHAR(20) NOT NULL COMMENT 'MYSQL/SQLSERVER',
  version VARCHAR(30) NOT NULL COMMENT '发布版本号，如 2.2.0',
  applied_at DATETIME NOT NULL,
  applied_by VARCHAR(50),
  remark VARCHAR(200),
  PRIMARY KEY (id),
  UNIQUE KEY uk_schema_scope (db_scope)
);
```

- 每次结构升级写入一行（同一 scope 覆盖式 upsert）；
- 应用启动与健康检查读取此表，与发布基线比较；
- 校区库版本落后时管理页标记 `DEGRADED`，不自动执行 DDL。

---

## 4. 校区库设计

### 4.1 表归属

| 域 | 表 | 归属 |
|---|---|---|
| 组织 | `org_dept / org_major / org_class` | 校区库 |
| 学生 | `stu_student` | 校区库 |
| 教务 | `edu_course / edu_offering / edu_enrollment` | 校区库 |
| 人事 | `hr_teacher` | 校区库 |
| 宿舍 | `dorm_building / dorm_room / dorm_assignment` | 校区库 |
| 财务 | `fin_bill` | 校区库 |
| 平台 | `sys_*` | 中心库（不在校区库创建） |

> 校区库不冗余 `sys_user`。账号 → 业务身份的映射通过中心库 `sys_user.subject_id` 完成。

### 4.2 字段增强

#### 4.2.1 `edu_offering`：选课窗口与排队开关

```sql
ALTER TABLE edu_offering
  ADD COLUMN enroll_start_time DATETIME NULL COMMENT '选课开始时间',
  ADD COLUMN enroll_end_time DATETIME NULL COMMENT '选课结束时间',
  ADD COLUMN queue_enabled TINYINT NOT NULL DEFAULT 1 COMMENT '是否启用排队';
```

用途：排队调度器判断窗口；未配置时按学期统一窗口（配置文件）处理。

#### 4.2.2 `fin_bill`：学生自助缴费留痕

新增支付流水表（V1 学生端缴费为模拟/线下确认，仍保留流水）：

```sql
CREATE TABLE fin_payment_record (
  id BIGINT NOT NULL AUTO_INCREMENT,
  bill_id BIGINT NOT NULL,
  student_id BIGINT NOT NULL,
  amount DECIMAL(10,2) NOT NULL,
  pay_channel VARCHAR(20) NOT NULL DEFAULT 'OFFLINE' COMMENT 'OFFLINE/CAMPUS_PAY/...',
  pay_no VARCHAR(64) COMMENT '外部支付流水号',
  status TINYINT NOT NULL DEFAULT 1 COMMENT '1成功/2失败',
  pay_time DATETIME,
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  create_by BIGINT,
  update_by BIGINT,
  version INT NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_pay_no (pay_no),
  KEY idx_pay_bill (bill_id),
  KEY idx_pay_student (student_id)
);
```

> 该表为交易表，不做逻辑删除。

#### 4.2.3 `stu_student`：学生端登录关联

V1 不新增字段：账号关联走中心库 `subject_id`。若后续需要“学生自助注册/找回密码”，再补 `user_id` 或 `bind_time`。

### 4.3 索引优化

在现有索引基础上补充（按 2000+ 在线查询模式）：

```sql
-- 开课列表：按学期 + 状态 + 课程/教师
CREATE INDEX idx_offering_semester ON edu_offering (semester, status, course_id);
-- 成绩/选课：按学生 + 状态
CREATE INDEX idx_enrollment_student_status ON edu_enrollment (student_id, status);
-- 账单：学生 + 状态 + 到期日
CREATE INDEX idx_bill_student_status ON fin_bill (student_id, status, due_date);
-- 住宿：学生 + 状态（在住查询）
CREATE INDEX idx_assignment_student_status ON dorm_assignment (student_id, status);
-- 学生列表：班级 + 状态
CREATE INDEX idx_student_class_status ON stu_student (class_id, status);
```

注意：现有学生/教师列表使用 `LIKE '%keyword%'`，无法命中普通索引。V1 保留（数据量 3 万以内可接受），M2 引入前缀搜索或全文索引（`ngram`）。

### 4.4 为什么不加 `campus_id`

校区库物理隔离，业务表**不需要** `campus_id`：

- 优点：无冗余字段、无越权过滤遗漏风险、索引更小；
- 例外：审计、跨校汇总表在中心库，必须带 `campus_id`；
- 如果未来改为逻辑隔离（单库多校区），再统一加列并回填，届时作为独立迁移评估。

### 4.5 异构数据库规范（MySQL 8.0 / SQL Server 2022）

**类型映射（逻辑模型 → 两套物理模型）**

| 逻辑类型 | MySQL 8.0 | SQL Server 2022 | 说明 |
|---|---|---|---|
| 主键 | `BIGINT AUTO_INCREMENT` | `BIGINT IDENTITY(1,1)` | 应用不依赖自增连续性 |
| 字符串 | `VARCHAR(n)` utf8mb4 | `NVARCHAR(n)` | 中文必须用 NVARCHAR |
| 长文本 | `TEXT` | `NVARCHAR(MAX)` | 不使用 JSON 类型 |
| 金额 | `DECIMAL(10,2)` / `DECIMAL(18,2)` | 同左 | 禁止 FLOAT/DOUBLE |
| 标记 | `TINYINT`（0/1） | `TINYINT`（0/1） | 不用 `BIT`，避免驱动映射差异 |
| 整数版本号 | `INT` | `INT` | 乐观锁沿用现有 `version` |
| 日期时间 | `DATETIME(3)` | `DATETIME2(3)` | 不用 `TIMESTAMP`，避免时区转换 |
| 日期 | `DATE` | `DATE` | — |
| JSON 内容 | `TEXT` | `NVARCHAR(MAX)` | 应用层序列化/反序列化 |

**标识符与保留字**

- 表名、列名统一小写 + 下划线；禁止使用 `user / order / key / type / plan / percent` 等保留字裸名。
- 不使用数据库大小写敏感特性；MySQL 使用 `_ai_ci`，SQL Server 使用默认 CI 排序规则。
- 标识符长度 ≤ 30，避免两库限制差异。

**禁止使用的厂商特性**

| 禁止项 | 原因 | 替代 |
|---|---|---|
| `LIMIT` / `OFFSET` 手写 | SQL Server 语法不同 | MyBatis-Plus 分页或 `DbDialect` |
| `SELECT ... FOR UPDATE` | SQL Server 不支持 | `WITH (UPDLOCK, ROWLOCK)`，由方言层生成 |
| `NOW()` / `CURDATE()` | 函数不同 | 应用侧 `LocalDateTime.now()` 传参 |
| `IFNULL` / `GROUP_CONCAT` / `DATE_FORMAT` | 函数不同 | 应用层处理或方言层封装 |
| `ON DUPLICATE KEY UPDATE` | SQL Server 无 | 先查后写 / `MERGE` 由方言层封装 |
| `JSON` / `ENUM` / `SET` 类型 | SQL Server 无对应 | `TEXT/NVARCHAR(MAX)` + 应用约束 |
| 部分唯一索引 | MySQL 不支持 | 应用层唯一性校验 + 巡检 |

**SQL Server 专项约束**

- 唯一索引对 NULL 只允许一行：可空列不建唯一索引，改由应用层保证。
- 单条 `INSERT` 最多 1000 行、单语句参数最多 2100 个：批量写入按 500 行/批，`IN` 列表 ≤ 1000。
- 分页深偏移性能较差：列表默认按主键倒序；M2 评估 keyset 分页。
- 事务尽量短，按固定顺序加锁，降低锁升级与死锁概率。
- 默认 schema 为 `dbo`，脚本显式带 schema 前缀。

**结构脚本与版本**

- 目录按厂商拆分（见 8.1），逻辑模型为准，两套脚本必须表达同一结构。
- 每库维护 `sys_schema_version`，发布时写入版本号。
- CI 对两套脚本做结构对比（表/列/索引/约束），不一致阻止合并。
- H2 demo 仅用于本地与单元测试，不作为方言验收依据。

---

## 5. 关键字段字典（变更部分）

### 5.1 `sys_user`

| 字段 | 类型 | 说明 |
|---|---|---|
| `campus_id` | BIGINT | 所属校区，登录后写入 JWT |
| `subject_type` | VARCHAR(10) | `STAFF` / `STUDENT`，决定学生端/教师端边界 |
| `subject_id` | BIGINT | 校区库业务 ID（学生 ID / 教师 ID） |
| `need_change_pwd` | TINYINT | 首次登录强制改密标记 |

#### 5.1.1 `sys_user_campus`

| 字段 | 类型 | 说明 |
|---|---|---|
| `user_id` | BIGINT | 中心库账号 ID |
| `campus_id` | BIGINT | 校区 ID |
| `subject_type` | VARCHAR(10) | `STAFF` / `STUDENT` |
| `subject_id` | BIGINT | 该校区库业务 ID（教师/学生） |
| `is_primary` | TINYINT | 主校区绑定，账号默认进入该校区 |
| `status` | TINYINT | 0 停用 / 1 启用；与账号状态联动 |

唯一性：`(user_id, campus_id)` 唯一；`(campus_id, subject_type, subject_id)` 唯一。

### 5.2 `sys_campus`

| 字段 | 说明 |
|---|---|
| `status` | 0 停用（登录拒绝）/ 1 启用 |
| `maintenance_mode` | 0 正常 / 1 只读 / 2 维护中 |
| `db_password_cipher` | `v1:` + Base64(IV + 密文)；密钥来自 `CAMPUS_CONFIG_SECRET` |
| `pool_min / pool_max` | 单实例连接池范围 |

### 5.3 `sys_role.data_scope`

| 值 | 逻辑 |
|---|---|
| `ALL` | 不追加校区条件；可切换校区 |
| `CAMPUS` | 强制当前 `campus_id`；教师仅能在任职映射内切换校区 |
| `SELF` | 强制 `subject_id`（学生本人 / 教师本人开课） |

---

## 6. 路由与数据范围映射

| 数据 | 路由来源 | 过滤字段 | 适用范围 |
|---|---|---|---|
| 学生/组织/教务/宿舍/账单 | 当前选中校区（默认主校区） | 物理库隔离 | CAMPUS/SELF |
| 教师跨校区授课 | `sys_user_campus` 映射 | 物理库隔离 + 当前校区映射的 `subject_id` | TEACHER |
| 切换校区 | `X-Campus-Code` 请求头 | 目标校区必须在账号映射内（`ALL` 不受限）+ 审计 | 全部角色 |
| 教师成绩 | 当前校区映射的 `subject_id` | `edu_offering.teacher_id = 当前校区 subject_id` | TEACHER |
| 学生自助 | 当前校区映射的 `subject_id` | `student_id = 当前校区 subject_id` | STUDENT |
| 中心库表 | 固定 `central` | 无 | 所有 |

**强制规则**：

1. 学生端接口一律忽略前端传入的 `studentId`，使用当前校区映射中的 `subject_id`；
2. 管理端查询必须经过 `DataScopeHelper`，不允许直接 `selectPage` 全表；
3. 切换校区仅允许目标校区在账号映射内（`ALL` 范围除外，且需 `system:campus:switch`），全程审计。

---

## 7. 加密与脱敏

| 对象 | 算法 | 存储 | 使用 |
|---|---|---|---|
| 校区库口令 | AES-256-GCM | `db_password_cipher` | 建连时解密，内存 char[]，不落日志 |
| 集成密钥 | AES-256-GCM | `secret_cipher` | 签名/验签时解密 |
| 手机号、邮箱 | 展示层脱敏 | 明文（业务需要） | 列表脱敏，导出需权限 + 审计 |
| JWT secret | 环境变量 | 不入库 | 启动校验 ≥ 32 字节，无默认值 |

密钥管理：`CAMPUS_CONFIG_SECRET`（Base64，32 字节）由运维注入；轮换提供双密钥版本前缀（`v1:` / `v2:`），V1 只实现 `v1`。

---

## 8. 初始化与迁移

### 8.1 新库创建

```sql
CREATE DATABASE campus_platform DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
CREATE DATABASE campus_bj       DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
-- 其余校区库在 M2 创建
```

脚本拆分建议：

```
backend/src/main/resources/db/
├── demo/                      H2（MySQL 模式）本地演示，沿用现有 schema.sql/data.sql
├── mysql/
│   ├── platform/              中心库结构：基线 + 增量脚本
│   └── campus/                校区库结构：基线 + 增量脚本
├── sqlserver/
│   └── campus/                SQL Server 2022 校区库结构：基线 + 增量脚本
├── data-platform.sql          角色/菜单/管理员/校区配置
├── data-campus.sql            演示或初始化业务数据
└── migrate/                   单库 → 双库迁移（按方言分别提供）
```

管理方式（推荐顺序）：

1. **中心库**：随应用启动执行结构升级（单库，可控），升级后写 `sys_schema_version`；
2. **校区库**：发布包附带对应厂商的增量脚本，在维护窗口按校区执行；应用只校验版本，不自动 DDL；
3. 不引入 Liquibase/Flyway 也可行，但必须保留“版本表 + 增量脚本 + 回滚脚本”；若后续方言分支增多，再评估迁移工具（Liquibase 的 `dbms` 分流更合适）。

现有 `schema.sql` / `data.sql` 保留在 `demo/`，仅用于 H2 单库演示；生产不再使用。

### 8.2 单库 → 双库迁移步骤

1. 备份现有 `campus` 库；
2. 建中心库（MySQL），执行 `mysql/platform/` 基线脚本；
3. 将 `sys_*` 表结构与数据迁入中心库；
4. 建北京校区库（MySQL），执行 `mysql/campus/` 基线脚本，将业务表迁入；
   - 若目标分校使用 SQL Server，则执行 `sqlserver/campus/` 基线脚本，迁移工具按方言转换数据类型；
5. 数据补齐：
   - `sys_user.campus_id = 1`（主校区）；
   - 管理员不建 `sys_user_campus`（走 `ALL`）；
   - 学生生成账号（用户名=学号，初始密码见 8.3），并写入 `sys_user_campus`（`campus_id=1`、`subject_type='STUDENT'`、`subject_id=stu_student.id`、`is_primary=1`）；
   - 教师生成账号，并写入主校区映射（`subject_id=hr_teacher.id`）；
   - 教师跨校区任职：按任职清单补充多条 `sys_user_campus` 记录；
6. 校验：各表行数、关键校验和（`COUNT(*) + MAX(id)`）、外键式引用抽查；
7. 切换配置：`sys_campus` 写入北京库连接信息，应用重启后路由到新库；
8. 回滚：保留旧 `campus` 库 7 天，出现问题时切回旧配置。

### 8.3 学生账号生成规则（建议）

| 项 | 规则 |
|---|---|
| 账号范围 | 全校唯一，一个学生一个账号 |
| 用户名 | 学号（全局唯一，`sys_user.username` 唯一索引） |
| 初始密码 | 随机 10 位（大小写+数字），导入时下发 |
| 首次登录 | `need_change_pwd = 1`，强制修改 |
| 角色 | `STUDENT`，`data_scope = SELF` |
| 关联 | `sys_user_campus`：`subject_type='STUDENT'`，`subject_id = 当前校区 stu_student.id`，`is_primary=1` |
| 跨校区就读 | 新增一条 `sys_user_campus`，不新建账号；主校区变化时更新 `is_primary` 与 `sys_user.campus_id` |

> 不使用“学号后 6 位/身份证后 6 位”作为初始密码，弱口令风险高。

### 8.4 数据一致性巡检（建议脚本）

- 中心库用户 `subject_id` 在校区库不存在；
- 校区库 `stu_student.dept_id/major_id/class_id` 悬空；
- `edu_offering.course_id/teacher_id` 悬空；
- `edu_enrollment` 孤儿记录；
- `fin_bill.student_id` 悬空。

巡检建议每日凌晨执行，结果写日志，M2 可接告警。

---

## 9. 容量与增长估算

| 表 | 单校区规模（3 万学生） | 年增长 | 说明 |
|---|---|---|---|
| `stu_student` | 3 万 | 1 万 | 主数据 |
| `edu_enrollment` | 60 万 | 20 万 | 每生每学期约 6-8 门 |
| `fin_bill` | 12 万 | 4 万 | 学费 + 住宿费等 |
| `dorm_assignment` | 3 万 | — | 在住 + 历史 |
| `sys_audit_log` | 500 万/年 | — | 建议 M2 分区或独立库 |
| `sys_outbox_event` | 50 万/年 | — | 已投递可归档 |

连接数核算（详见架构 5.6）：单实例对单校区池上限 16，4 实例最坏 64；MySQL `max_connections ≥ 500`。

---

## 10. 一致性与约束

| 场景 | 保证方式 |
|---|---|
| 选课不超卖 | `uk_enrollment(student_id, offering_id)` + 行锁 |
| 重复缴费 | 幂等键 + `fin_payment_record.pay_no` 唯一 |
| 学生/教师删除 | 应用层引用检查（V1 已实现学生/教师） |
| 院系/专业/班级删除 | 有下级即拒绝；删除院系需同时校验中心库用户引用 |
| 住宿床位 | `uk_room_bed(room_id, bed_no)` + 容量校验 |
| 跨库引用 | 应用层校验 + 每日巡检 |
| 外部事件 | Outbox + 事件 ID 幂等 |
| 统一账号学号唯一 | `sys_user.username` 唯一索引；建档前查重 |
| 教师跨校区开课 | 目标校区必须存在该教师的 `sys_user_campus` 映射，且 `subject_id` 与 `hr_teacher.id` 一致 |
| 财务只读 | 开放接口无写方法；汇总表仅同步任务可写，业务侧只读 |
| 结构版本 | 每库 `sys_schema_version` 与发布基线一致；落后阻断发布 |
| 方言一致性 | 一个校区库只允许一种方言；CI 对 MySQL/SQL Server 脚本做结构对比 |

---

## 11. 备份与归档

| 对象 | 策略 |
|---|---|
| 校区库（MySQL） | 每日全备 + binlog 增量；保留 30 天 |
| 校区库（SQL Server） | 每日全备 + 事务日志备份；保留 30 天；定期做恢复演练 |
| 中心库（MySQL） | 每日全备；保留 90 天 |
| 结构升级前 | 强制全备 + 记录 `sys_schema_version` 快照 |
| 审计日志 | 按月归档到冷存储（M2） |
| Outbox | `SENT` 超过 30 天归档/清理 |
| 迁移前 | 强制全备并记录校验和 |
