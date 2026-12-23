# 校园管理系统 — 代码设计说明书 V2

| 项 | 内容 |
|---|---|
| 文档版本 | V2.5 |
| 状态 | 设计定稿（待评审） |
| 依据 | [architecture-v2.md](architecture-v2.md)、[data-design-v2.md](data-design-v2.md)、[api-spec-v1.md](api-spec-v1.md) |
| 基线代码 | 当前 `develop` 分支（单校区版本） |
| 说明 | 本文只描述设计与改造清单，**不含实现代码**；实施按第 10 章批次推进 |

> 修订记录：V2.1 增加教师跨校区授课（账号-校区映射、按校区切换）、统一学生账号体系；财务开放接口明确只读。V2.2 支持异构数据库（MySQL 8.0 / SQL Server 2022），增加方言层与存量 SQL 改造清单。V2.3 按 **10 万注册 / 5 万同时在线 / 峰值 7–8 万 QPS** 增加 cell 路由配置、Caffeine 本地缓存、连接池与队列分片、MQ 预留。V2.4 为外校接入预留租户上下文、`tenant_id` 注入与租户级配置，不改变 V1 行为。V2.5 同步架构第 9 章：新增 `mobile/` 模块（设备、版本/灰度、`/m/**` 聚合、推送编排）、`PushGateway` 独立工程；明确 PC 端为浏览器 B/S，无桌面客户端代码；修正拦截器链顺序为 `TenantResolver → AppVersionGuard → AuthInterceptor → CampusRoutingInterceptor → DataScopeInterceptor`。

---

## 1. 设计目标与约束

1. 在现有模块化单体上增量演进，不推倒重来；现有接口路径与前端页面尽量保持兼容。
2. 新增能力按“包 = 模块”隔离：`campus`、`portal`、`integration`、`infra` 不反向依赖业务模块。
3. 业务模块之间继续“单跳关联”，不做跨校区、跨库联表。
4. 所有新增开关默认“多校区关闭”时退回现有单库行为，保证 demo 与既有测试可直接运行。
5. 依赖注入统一使用构造器注入（与现有代码一致），不使用字段 `@Autowired`。
6. 响应体、异常、分页继续使用 `R<T>`、`BizException`、`PageResult<T>`。

---

## 2. 现状基线（改造起点）

| 关注点 | 现有实现 | V2 需要的改动 |
|---|---|---|
| 认证 | [JwtUtil](../backend/src/main/java/com/campus/security/JwtUtil.java) 签发 access/refresh，含 `tv` | claim 增加 `tid / campus / st / sid / ds` |
| 拦截器 | [AuthInterceptor](../backend/src/main/java/com/campus/security/AuthInterceptor.java) 每请求查 `sys_user` 校验 `token_version` | 改为 Redis 快照优先，查库兜底；权限以缓存为准 |
| 权限 | `@RequirePermission` + [CurrentUser](../backend/src/main/java/com/campus/security/CurrentUser.java) | 增加数据范围、校区、业务主体；学生端接口独立 |
| 数据源 | `application.yml` 固定单 MySQL | 引入 dynamic-datasource：`central` + `campus_{code}` |
| 数据库方言 | 仅 MySQL；Mapper 中存在 `LIMIT`、`FOR UPDATE`、`NOW()` | 引入 `DbDialect` + `databaseIdProvider`；存量 SQL 全部改造 |
| 配置 | [WebConfig](../backend/src/main/java/com/campus/config/WebConfig.java) 注册拦截器 + CORS `*` | 注册校区路由/维护拦截器；CORS 白名单 |
| MyBatis | [MybatisPlusConfig](../backend/src/main/java/com/campus/config/MybatisPlusConfig.java) 分页 + 乐观锁 | 保持；分页上限 200 不变 |
| 前端路由 | [router/index.ts](../frontend/src/router/index.ts) 菜单驱动动态路由 | 增加学生端布局与角色分流 |
| 前端权限 | [directives/permission.ts](../frontend/src/directives/permission.ts) `v-perm` | 保持；补学生端按钮权限 |
| 前端存储 | [stores/auth.ts](../frontend/src/stores/auth.ts) 存 token/用户/菜单 | 增加 `campus`、`dataScope`、切换校区方法 |

---

## 3. 目标包结构

```
com.campus
├── CampusApplication.java
├── auth/                     现有：登录、刷新、登出
├── security/                 现有：JWT、拦截器、权限注解
├── common/                   现有：R/PageResult/BizException/实体基类
│   └── data/                 新增：DataScope、DataScopeHelper、DataScopeGuard
├── config/                   现有：WebConfig、MybatisPlusConfig、MetaObjectHandler
├── campus/                   新增：校区与数据源
│   ├── config/               CampusContext、CampusDataSourceManager、CampusRoutingInterceptor
│   │                          MaintenanceGuard、CampusHealthScheduler、DataSourceCrypto
│   ├── controller/           CampusController
│   ├── dto/                  CampusSaveRequest、CampusTestRequest
│   ├── entity/               SysCampus、SysCampusHealth
│   ├── mapper/               SysCampusMapper、SysCampusHealthMapper
│   ├── service/              CampusService、CampusHealthService、UserCampusService
│   └── vo/                   CampusVO、CampusHealthVO、CampusTestVO、CampusOption
├── tenant/                   新增（V2.4 预留）：租户
│   ├── config/               TenantContext、TenantResolver、TenantRoutingFilter
│   ├── entity/               SysTenant
│   ├── mapper/               SysTenantMapper
│   └── service/              TenantService（V1 只返回租户 1，不做切换）
├── mobile/                   新增（M2 启用，V1 建骨架）：移动端支撑
│   ├── config/               AppVersionGuard（426 强更拦截）、MobileRequestContext
│   ├── controller/           MConfigController、MHomeController、MDeviceController
│   ├── dto/                  DeviceRegisterRequest
│   ├── entity/               SysUserDevice、SysAppVersion、SysPushMessage
│   ├── mapper/               SysUserDeviceMapper、SysAppVersionMapper、SysPushMessageMapper
│   ├── service/              MobileConfigService、MobileHomeService、DeviceService、PushDispatchService
│   └── vo/                   MConfigVO、MHomeVO、DeviceVO
├── infra/                    新增：基础设施
│   ├── db/                   DbType、DbDialect、MySqlDialect、SqlServerDialect、DialectRegistry
│   │                          CampusDataSourceFactory、SchemaVersionService、MultiDbPaginationInterceptor
│   ├── redis/                RedisConfig、RedisKeys、RateLimitService、IdempotencyService、DistributedLock
│   ├── cache/                AuthCacheService、CacheEvictor
│   └── queue/                EnrollmentQueueService、QueueDispatcher、QueueTicket、QueueStatus
├── portal/                   新增：学生自助
│   ├── controller/           MyProfileController、MyScheduleController、MyGradeController、MyBillController
│   ├── service/              PortalService
│   └── vo/                   MyProfileVO、MyScheduleVO、MyGradeVO、MyBillVO、PayResultVO
├── integration/              新增：外部系统集成
│   ├── adapter/              ExternalSystem、LibraryAdapter、FinanceAdapter、IdentityAdapter
│   ├── client/               IntegrationClient、SignatureUtil、IntegrationResult
│   ├── entity/               SysIntegrationConfig、SysOutboxEvent
│   ├── mapper/               SysIntegrationConfigMapper、SysOutboxEventMapper
│   ├── service/              IntegrationConfigService、OutboxService、LibraryTicketService
│   ├── scheduler/            OutboxRelayScheduler
│   ├── controller/           IntegrationConfigController
│   └── openapi/              OpenApiAuthFilter、FinanceOpenController（M2）
├── academic/                 现有：课程、开课、选课、成绩
├── student/                  现有：学生、组织
├── hr/                       现有：教师
├── dorm/                     现有：宿舍
├── finance/                  现有：账单
├── system/                   现有：用户、角色、菜单
│   ├── entity/                SysUserCampus（新增：账号-校区映射）
│   └── mapper/                SysUserCampusMapper（新增）
└── dashboard/                现有：仪表盘
```

依赖方向：`campus / infra / integration` 可以被业务模块引用；`portal` 依赖业务模块；业务模块**不引用** `portal`。`integration` 不引用 `portal`。

---

## 4. 关键类设计

### 4.1 校区与数据源

#### `CampusContext`

```java
public final class CampusContext {
    public static void set(CampusMeta meta);
    public static CampusMeta get();          // 未设置返回 null
    public static String code();             // 数据源 key 后缀
    public static Long campusId();           // 未设置返回 null
    public static void clear();
}
```

`CampusMeta`：`id / code / name / status / maintenanceMode / dataSourceKey`。

#### `CampusDataSourceManager`

```java
@Component
public class CampusDataSourceManager {
    void loadAll();                                  // 启动加载启用校区
    void register(SysCampus campus);                 // 按 db_type 选驱动/URL → Hikari → addDataSource
    void unregister(String code);                    // 移除并关闭池
    CampusTestVO testConnection(CampusSaveRequest req); // 临时连接测试，用完即关
    CampusHealthVO check(String code);               // 探测 + 池指标 + 版本 + 结构版本
    boolean exists(String key);
}
```

要点：

- 使用 `DynamicRoutingDataSource` 的 `addDataSource / removeDataSource` 实现热加载；`central` 在配置中静态注册。
- 数据源创建时按 `sys_campus.db_type` 选择方言、驱动与 URL 模板；MySQL 与 SQL Server 使用同一套 Hikari 参数。
- 数据源创建参数：`pool_min/pool_max/connect_timeout_ms` 来自 `sys_campus`；`validationTimeout` 3s；`idleTimeout` 30min；`maxLifetime` 30min。
- 密码解密失败、连不通时不抛到启动流程，仅记录该校区 `DOWN`，其他校区可用。
- 单例缓存 `Map<String, CampusMeta>`，保存配置后刷新。

#### `CampusRoutingInterceptor`

```java
@Component
public class CampusRoutingInterceptor implements HandlerInterceptor {
    boolean preHandle(...);        // 解析 X-Campus-Code（ALL 权限）→ 校验 → push 数据源 → MaintenanceGuard 校验
    void afterCompletion(...);     // pop 数据源 + 清理 CampusContext
}
```

注册顺序（`WebConfig`，与架构 3.3 拦截器链一致）：

1. `TenantResolver`（Host → 租户，V1 恒为 1）
2. `AppVersionGuard`（仅移动端：低于最低版本返回 426；PC 端无 `X-OS` 头则跳过）
3. `AuthInterceptor`（认证 + 接口权限）
4. `CampusRoutingInterceptor`（校区解析 + 数据源切换）
5. `MaintenanceGuard`（只读/维护拦截）
6. `DataScopeInterceptor`（数据范围兜底）

`/api/v1/auth/**`、`/actuator/**`、`/api/v1/m/config` 排除校区路由；`/open-api/**` 走独立鉴权过滤器。

维护模式细则（与架构 4.4 对齐）：

| 模式 | GET | 写请求 |
|---|---|---|
| 1 只读 | 正常 | 409（`BizException(409, "校区维护中，暂不可提交")`） |
| 2 维护中 | 403（仅超管可进） | 403 |

#### `CampusService`

```java
PageResult<CampusVO> page(long page, long size, String keyword);
List<CampusOption> options();                       // 仅返回启用校区（脱敏）
void create(CampusSaveRequest req);
void update(Long id, CampusSaveRequest req);
void updateStatus(Long id, int status);
void updateMaintenance(Long id, int mode);
CampusVO detail(Long id);                           // 口令掩码
CampusMeta resolve(CurrentUser user, String headerCampusCode); // 校区解析与越权校验
```

`resolve` 规则：

- `headerCampusCode` 非空 → 目标校区必须在该账号的 `assignments` 内；`ALL` 范围不受映射限制，但需具备 `system:campus:switch`；普通教师/学生在映射内切换无需额外权限码；
- 否则取账号主校区（`is_primary = 1`）；
- 校区不存在/停用 → 403/503；
- 解析成功后，用该校区映射的 `subject_id` 覆盖 `CurrentUser.subjectId`，供业务与数据范围使用。

#### `UserCampusService`

```java
@Service
public class UserCampusService {
    List<CampusAssignment> list(Long userId);                       // 可访问校区及 subject_id
    CampusAssignment resolve(Long userId, String campusCode);       // 映射校验，失败抛 403
    Long subjectIdOf(Long userId, Long campusId);                   // 当前校区业务 ID
    void bind(Long userId, Long campusId, String subjectType, Long subjectId, boolean primary);
    void unbind(Long userId, Long campusId);
}
```

要点：

- 映射缓存在 `AuthCacheService` 的用户快照中，TTL 5 分钟；账号、教师档案、学生档案变更时主动失效。
- 学生通常只有一条映射；教师可多条；管理员无映射但 `data_scope=ALL`。
- 映射缺失时返回明确提示「该校区无您的任职/就读信息」，而不是 403 空白页。

#### `CampusHealthScheduler`

```java
@Scheduled(fixedDelay = 30_000)
void checkAll();      // 线程池并发探测，超时 2s，upsert sys_campus_health
```

#### `DataSourceCrypto`

```java
String encrypt(String plain);     // AES-256-GCM，输出 v1:base64(iv+cipher)
String decrypt(String cipher);
```

密钥来自 `campus.security.config-secret`（Base64，32 字节）；启动校验，不合法直接启动失败。

### 4.2 认证与权限

#### `CurrentUser`（扩展）

```java
private Long campusId;                      // 当前校区
private String campusCode;
private String subjectType;                 // STAFF / STUDENT
private Long subjectId;                     // 当前校区的业务 ID（学生/教师）
private String dataScope;                   // ALL / CAMPUS / SELF
private List<CampusAssignment> assignments; // 账号可访问的校区及对应 subject_id

boolean isStudent();
boolean isTeacher();
boolean isAllScope();
boolean canAccessCampus(String campusCode);
Long subjectIdOf(String campusCode);
```

#### `UserSnapshot`（Redis 缓存对象）

```java
Long userId; String username; String realName;
Integer status; Integer tokenVersion;
Long campusId; String campusCode;
String subjectType; Long subjectId; String dataScope;
List<CampusAssignment> assignments;
Set<String> roles; Set<String> perms;
```

#### `AuthCacheService`

```java
UserSnapshot load(Long userId);        // cache-aside：Redis → 中心库 → 回填（TTL 5min）
void evict(Long userId);               // 改密/停用/删除
void evictPerms(Long userId);          // 角色/菜单变更后
```

缓存不可用时**降级为查库**，不阻断登录。

#### `AuthInterceptor`（改造）

```java
Claims claims = jwtUtil.parseAccess(token);
UserSnapshot snapshot = authCacheService.load(userId);
if (snapshot == null || snapshot.status != 1) → 401
if (claims.tv != snapshot.tokenVersion) → 401
CurrentUser user = snapshot.toCurrentUser();
AuthContext.set(user);
// 权限校验：snapshot.perms（非 JWT 内 perms）
```

#### `JwtUtil`（扩展）

```java
String createAccessToken(Long userId, String username, String realName,
        List<String> roles, List<String> perms, int tokenVersion,
        Long campusId, String subjectType, Long subjectId, String dataScope);
```

claim 约定：`type / tv / tid / campus / st / sid / ds`。`tid` 为租户，V1 固定 1，校验先放行。refresh token 只带 `tv`，不带业务身份，刷新时重新组装。

#### `DataScopeHelper`

```java
public final class DataScopeHelper {
    static boolean isSelf();
    static Long selfSubjectId();
    static void assertCampus(Long campusId);                        // 非 ALL 时校验
    static <T> LambdaQueryWrapper<T> studentScope(LambdaQueryWrapper<T> w,
            SFunction<T, ?> studentIdColumn);                        // SELF 时追加 student_id = sid
    static <T> LambdaQueryWrapper<T> deptScope(LambdaQueryWrapper<T> w,
            SFunction<T, ?> deptIdColumn, Long campusId);            // CAMPUS 时追加 dept 归属校验
}
```

使用规约：

- 管理端列表：至少调用 `assertCampus`；
- 学生端：必须 `studentScope`；
- 教师端成绩：`offering.teacherId == subjectId` 校验放在 `OfferingService`。

### 4.3 并发与排队

#### `RateLimitService`

```java
boolean tryAcquire(String key, int limit, Duration window);
void check(String key, int limit, Duration window, String message);  // 超限抛 BizException(429)
```

Redis Lua 实现固定窗口/滑动窗口计数；key 由 `RedisKeys.rate(scope, userId, api)` 生成。
默认配额集中在 `RateLimitProperties`：登录、选课、写接口、读接口。

#### `IdempotencyService` + `@Idempotent`

```java
boolean begin(String key, Duration ttl);   // SETNX
void complete(String key);
```

`@Idempotent(ttlSeconds = 600)` 标注在选课、缴费、住宿分配等写接口；从请求头 `Idempotency-Key` 取值，缺失时按“用户 + 路径 + 请求体摘要”生成。重复请求返回 409「请勿重复提交」。

#### `EnrollmentQueueService`

```java
QueueTicket join(Long offeringId);                 // 校验窗口/开关 → ZADD → 票据
QueueStatus status(String ticketId);               // WAITING/ADMITTED/EXPIRED + 排队号
void consume(String ticketId, Long offeringId);    // 选课成功后删除票据
int release(Long offeringId, int batchSize);       // 由调度器调用
```

Redis 结构：

| Key | 类型 | 说明 |
|---|---|---|
| `queue:enroll:{offeringId}:waiting` | ZSET | member=ticketId，score=进入时间 |
| `queue:enroll:ticket:{ticketId}` | HASH | userId/offeringId/status/expireAt |
| `queue:enroll:{offeringId}:admitted` | SET | 已放行票据，TTL 30s |

`QueueDispatcher`：`@Scheduled(fixedDelayString = "${campus.queue.enroll.interval-ms:200}")`，逐个活跃开课放行 `batch-size`。

- 队列 key 统一带 cell 前缀（`queue:enroll:{cell}:{offeringId}:...`），调度器只处理本 cell 的开课，避免全站扫描；各 cell 的放行速率独立配置。
- 票据 TTL 到期自动清理，ZSET 中过期成员由调度器惰性剔除，不依赖额外清扫任务。

`EnrollmentService.enroll` 调整：

1. 若开课 `queueEnabled=1` 且处于窗口 → 校验票据状态 `ADMITTED`；
2. 否则按原逻辑（限流 + 唯一索引 + 行锁）；
3. Redis 不可用 → 跳过排队校验，记录降级日志。

#### 缓存失效点

| 写操作 | 需删除的缓存 |
|---|---|
| 修改用户/角色/菜单 | `auth:user:{id}` / `auth:perms:{id}` |
| 停用/删除用户 | `auth:user:{id}` |
| 保存校区配置 | `campus:meta:{code}` |
| 开课增删改 | `academic:offerings:{campus}:{semester}` |
| 选课/退课/成绩 | `portal:schedule:{studentId}:{semester}` |
| 任意写操作 | 广播 `cache:evict:{key}`（Redis Pub/Sub）→ 各实例清除同名 Caffeine L1 条目 |

### 4.4 集成

#### 适配器 SPI

```java
public interface LibraryAdapter {
    SsoTicket issueTicket(Long studentId, String studentNo, String name);
    List<BorrowRecord> borrowRecords(Long studentId);
}

public interface FinanceAdapter {
    List<FinanceBill> fetchBills(String campusCode, String semester);  // M2
}
```

实现类：`StubLibraryAdapter`（V1，返回“未接入”）、`HttpLibraryAdapter`（M2）。

#### `IntegrationClient`

```java
<T, R> IntegrationResult<R> post(ExternalSystem system, String path, T body, Class<R> type);
```

超时 3s、重试 3 次（仅幂等请求）、HMAC-SHA256 签名头：
`X-App-Id / X-Timestamp / X-Nonce / X-Signature`。

#### `OutboxService` + `OutboxRelayScheduler`

```java
void append(String systemCode, String eventType, String aggregateType,
            Long aggregateId, Object payload);
@Scheduled(fixedDelay = 5_000)
void relay();       // 批量 200，成功 SENT，失败退避
```

业务写操作在**同一事务**内调用 `append`；投递在事务外。

#### `LibraryTicketService`

```java
String issueTicket(Long studentId, String studentNo, String name);
```

签发 60 秒 JWT（`type=library_ticket`、`aud=library`、`sub=studentNo`），V1 仅返回票据，不跳转。

### 4.5 学生端

#### `PortalService`

```java
MyProfileVO profile(Long studentId);
List<MyScheduleVO> schedule(Long studentId, String semester);
List<MyGradeVO> grades(Long studentId, String semester);
List<MyBillVO> bills(Long studentId, Integer status);
PayResultVO pay(Long studentId, Long billId, String idempotencyKey);
```

约束：

- `studentId` 一律取 `AuthContext.get().getSubjectId()`，Controller 不接受前端传入；
- `pay` 校验账单归属、状态，写 `fin_payment_record`，更新 `fin_bill` 用原子更新（沿用 `BillService`）；
- 查询走单跳关联（学生 ID → 选课 → 开课 → 课程；学生 ID → 账单）。学生 ID 取当前校区映射的 `subject_id`；切换校区后重新查询，V1 不做跨校合并。

### 4.6 异构数据库与方言层

#### `DbDialect` 与注册表

```java
public enum DbType { MYSQL, SQLSERVER }

public interface DbDialect {
    DbType type();
    String driverClass();
    String jdbcUrl(String host, int port, String database, String params);
    String versionSql();                       // MySQL: SELECT VERSION()；SQL Server: SELECT @@VERSION
    String forUpdateSql(String baseSql, String tableAlias); // 行锁语法
    String limitSql(String baseSql, int offset, int size);
    String currentTimestampExpr();
    int maxBatchSize();                        // SQL Server 500，MySQL 1000
    int maxInListSize();                       // SQL Server 1000
}
```

实现：`MySqlDialect`、`SqlServerDialect`；`DialectRegistry.get(DbType)`。校区数据源创建时同时绑定方言，`CampusContext` 暴露当前方言供服务层/Provider 使用。

- MySQL 行锁：`... FOR UPDATE`
- SQL Server 行锁：`... WITH (UPDLOCK, ROWLOCK)`（hint 位于表名之后，必须由 Provider 按方言拼接完整 SQL）

#### 存量 SQL 改造清单（必须完成）

| 文件 | 现状 | 改造方式 |
|---|---|---|
| [EduCourseMapper.java](../backend/src/main/java/com/campus/academic/mapper/EduCourseMapper.java#L47) | `ORDER BY id LIMIT 20` | 改为 MP `Page` + `selectList`，由分页插件按方言生成 |
| [HrTeacherMapper.java](../backend/src/main/java/com/campus/hr/mapper/HrTeacherMapper.java#L56) | `LIMIT 20` | 同上 |
| [DormRoomMapper.java](../backend/src/main/java/com/campus/dorm/mapper/DormRoomMapper.java#L53) | `LIMIT 50` | 同上 |
| [SysUserMapper.java](../backend/src/main/java/com/campus/system/mapper/SysUserMapper.java#L19) | `LIMIT 1` | 改为 `selectList` + `Page(1,1)` 取首条，由分页方言生成 |
| [StuStudentMapper.java](../backend/src/main/java/com/campus/student/mapper/StuStudentMapper.java#L62) | `LIMIT 20` | MP 分页 |
| [EduOfferingMapper.java](../backend/src/main/java/com/campus/academic/mapper/EduOfferingMapper.java#L58) | `LIMIT 30` | MP 分页 |
| [DormRoomMapper.java](../backend/src/main/java/com/campus/dorm/mapper/DormRoomMapper.java#L59) | `FOR UPDATE` | `@SelectProvider` 调用 `DbDialect.forUpdateSql` |
| [StuStudentMapper.java](../backend/src/main/java/com/campus/student/mapper/StuStudentMapper.java#L67) | `FOR UPDATE` | 同上 |
| [EduOfferingMapper.java](../backend/src/main/java/com/campus/academic/mapper/EduOfferingMapper.java#L64) | `FOR UPDATE` | 同上 |
| [FinBillMapper.java](../backend/src/main/java/com/campus/finance/mapper/FinBillMapper.java#L49) | `update_time = NOW()` | 改为 `update_time = #{now}`，服务层传 `LocalDateTime.now()` |

规则：

- 新增 Mapper 禁止直接写 `LIMIT / FOR UPDATE / NOW() / IFNULL / ON DUPLICATE KEY`；
- 必须分方言时使用 `_databaseId == 'mysql' / 'sqlserver'` 分支，且在两库各有集成测试；
- 注释型 SQL（`@Select`）优先改为 XML 或 Provider，便于方言分支。

#### MyBatis 配置

```java
@Bean
DatabaseIdProvider databaseIdProvider() {
    VendorDatabaseIdProvider provider = new VendorDatabaseIdProvider();
    provider.setProperties(Map.of("MySQL", "mysql", "Microsoft SQL Server", "sqlserver"));
    return provider;
}
```

分页：优先使用 MyBatis-Plus `PaginationInnerInterceptor` 的连接自动方言识别；若多数据源下识别不稳定，使用 `MultiDbPaginationInterceptor`，在每次执行时从当前连接 URL 解析 `DbType` 再委托对应方言。

#### 结构版本

```java
public class SchemaVersionService {
    String current(String dsKey);                       // 读 sys_schema_version
    boolean compatible(String dsKey, String expected);  // 与发布基线比较
    void record(String dsKey, String version, String by);
}
```

- 中心库启动自动升级并记录版本；校区库只读校验；
- 健康检查与管理页展示 `dbType / dbVersion / schemaVersion`；
- 版本落后：管理页标记 `DEGRADED`，写入审计，不自动执行 DDL。

#### 测试矩阵

| 环境 | 用途 | 必跑 |
|---|---|---|
| H2（MySQL 模式） | 本地/单元测试 | 编译、基础 CRUD |
| MySQL 8.0 | 北京校区、正式验收 | 全量回归 + 并发/排队压测 |
| SQL Server 2022 | 分校验收 | 全量回归 + 行锁/分页/批量专项 + 迁移脚本 |

---

### 4.7 租户上下文（V2.4 预留，V1 行为不变）

#### `TenantContext`

```java
Long getTenantId();          // 默认 1；未启用时恒为 1
void set(Long tenantId);
void clear();
boolean isMultiTenant();
```

#### `TenantResolver`

```java
Long resolve(HttpServletRequest request);
```

解析顺序：

1. `campus.tenant.enabled = false`（V1/M2 默认）→ 直接返回 1，**不查库、不读缓存**；
2. 打开后：网关注入的 `X-Tenant-Code` → Caffeine 本地缓存 → 中心库 `sys_tenant`；
3. JWT 中 `tid` 与解析结果不一致 → 403；
4. `/platform/**`（平台运维）不适用租户，走独立鉴权域。

#### 注入点

| 位置 | 做法 |
|---|---|
| JWT | claim 增加 `tid`，V1 固定 1 |
| 拦截器链 | `TenantResolver` → `AppVersionGuard`（移动端强更/灰度）→ `AuthInterceptor` → `CampusRoutingInterceptor` → `DataScopeInterceptor` |
| MyBatis | `TenantLineInnerInterceptor` 按开关注册；V1 关闭，SQL 与现在完全一致 |
| Redis | `RedisKeys` 统一拼接 `t:{tenant}:`；V1 可写死 `t:1:` |
| 数据源 | key 由 `tenant:campus` 组成，T1 档位映射同一库 |
| Outbox / 审计 | 写入时由上下文填充 `tenant_id` |

#### 兼容约束

- 开关关闭时拦截器直接放行，**不增加任何数据库或缓存调用**；
- 打开后租户解析失败直接 403，**不兜底到租户 1**（防止串数据）；
- 平台运维接口与租户业务接口不在同一鉴权域，token 不通用。

### 4.8 移动端支撑与推送（M2 启用，V1 仅建骨架与表）

#### 关键类

| 类 | 职责 | 关键约束 |
|---|---|---|
| `AppVersionGuard` | 读取 `X-OS` / `X-App-Version`，低于 `min_supported_code` 直接返回 426（仅放行 `/m/config`） | PC 端无此头时跳过；不查库，走 L1 缓存（TTL 60 s） |
| `MobileConfigService` | 组装 `/m/config`：强更门槛、灰度命中、公告、功能开关 | 灰度按 `userId` 哈希取模命中 `gray_ratio`；`latestVersion` 取已发布且命中的最高版本 |
| `MobileHomeService` | 聚合 `/m/home`：个人信息、今日课表、待缴账单、未读通知、最近成绩 | 只调各业务域读服务（依赖规则 D7：不得直接调 Mapper）；payload ≤ 60 KB；支持 ETag（按 `userId + updatedAt` 生成） |
| `DeviceService` | `POST /m/devices` 上报设备与推送令牌；退出登录/踢下线时解绑 | 唯一键 `uk_device(tenant_id, device_id)`，重复上报只更新 |
| `PushDispatchService` | 消费 Outbox 推送事件，写 `sys_push_message`，调用 `PushGateway` | 业务事务不直接推；失败退避 1/5/30 s，超 3 次置 `FAILED` |
| `PushGateway` 独立工程 | 封装 APNs / HarmonyOS Push Kit / 安卓厂商通道；令牌清理、到达率统计 | **独立部署（2 台 4C8G）**，不占业务集群；业务代码通过 `PushClient` 接口调用，不感知厂商 SDK（D8） |

#### 接口

`/api/v1/m/**` 的字段级定义见 [api-spec-v1.md](api-spec-v1.md) 3.17–3.18 与第 2 章清单，模块内不重复定义契约；接口实现必须与 api-spec 一致。

#### 新增配置项

```yaml
campus:
  mobile:
    enabled: false                 # V1 关闭，M2 打开
    push-gateway-url: http://push-gateway:8080
    force-update-exempt-paths: /api/v1/m/config
    gray-enabled: true
```

#### 移动端相关约定

| 项 | 约定 |
|---|---|
| 令牌 | access + refresh 一次性轮换；refresh 重放判定为泄露（该设备全部失效 + 告警） |
| 离线 | 仅课表/成绩/账单只读快照可缓存；**选课、缴费必须在线** |
| 推送内容 | 只发摘要 + 业务 ID，不含成绩、金额、身份证 |
| 版本支持 | 服务端兼容最近 6 个月客户端版本，接口只增字段不删字段 |

> PC 端说明：PC 端就是浏览器 B/S，**无桌面客户端代码**（不引入 Electron/Tauri）。前端按 [architecture-v2.md](architecture-v2.md) 9.9.3 的验收项实现（首屏 ≤ 500 KB gzip、> 1,000 行服务端分页、A4 打印、防重复提交等）。

---

## 5. 关键流程时序

### 5.1 登录

```
前端 → AuthController.login
  → AuthService：校验密码/状态 → 读角色、权限、校区映射（`sys_user_campus`）
  → 取主校区映射的 subjectId；快照写入全部可访问校区
  → JwtUtil 签发 access(含 tid/campus/st/sid/ds) + refresh
  → 写 Redis auth:user:{id}
  → 返回 token、用户、角色、权限、菜单、校区、dataScope
前端：学生 → /my/schedule；教职工 → /dashboard
```

### 5.2 普通业务请求

```
Nginx → AuthInterceptor（JWT + Redis 快照 + tv 校验 + @RequirePermission）
     → CampusRoutingInterceptor（解析校区 → 映射校验 → 取当前校区 subjectId → push DS key）
     → MaintenanceGuard（只读拦截写请求）
     → Controller → Service（DataScopeHelper）→ Mapper（当前校区库）
     → afterCompletion：pop DS + clear Context
```

### 5.3 选课排队

```
前端 → join(offeringId) → 票据（WAITING，排队号）
     → 轮询 status → ADMITTED
     → POST /enrollments（Idempotency-Key + 票据）
     → 校验票据 → 原子条件更新扣减名额 + 唯一索引兜底 → 写入 → consume 票据
     → 删除课表缓存
```

### 5.4 校区维护

```
管理员 → PUT /campuses/{id}/maintenance {mode:1}
  → 更新 sys_campus → 刷新 CampusContext 缓存
学生/教师请求 → MaintenanceGuard：
  mode=1 只读：写请求 409，读请求正常
  mode=2 维护中：全部请求 403（仅超管可进）
前端 → 顶部横幅「校区维护中」，维护页展示预计恢复时间
```

### 5.5 健康检查

```
CampusHealthScheduler（30s）→ 并发探测启用校区
  → SELECT 1 + 池指标 → upsert sys_campus_health
  → 页面轮询 /campuses/health/overview 展示状态灯
```

### 5.6 外部事件投递

```
业务事务 → OutboxService.append（同事务）
OutboxRelayScheduler（5s）→ 取 PENDING
  → IntegrationClient.post → 成功 SENT / 失败退避重试
```

---

## 6. 接口设计

### 6.1 新增/变更接口

| 方法 | 路径 | 权限 | 说明 |
|---|---|---|---|
| GET | `/api/v1/campuses` | `system:campus:view` | 校区分页（口令掩码） |
| GET | `/api/v1/campuses/options` | 登录 | 启用校区下拉 |
| POST | `/api/v1/campuses` | `system:campus:add` | 新增校区 |
| PUT | `/api/v1/campuses/{id}` | `system:campus:edit` | 编辑（含数据源） |
| DELETE | `/api/v1/campuses/{id}` | `system:campus:delete` | 删除（非主校区、无用户） |
| POST | `/api/v1/campuses/test` | `system:campus:edit` | 测试连接 |
| PUT | `/api/v1/campuses/{id}/status` | `system:campus:edit` | 启停 |
| PUT | `/api/v1/campuses/{id}/maintenance` | `system:campus:edit` | 正常/只读/维护 |
| GET | `/api/v1/campuses/{id}/health` | `system:campus:view` | 单校区健康 |
| GET | `/api/v1/campuses/health/overview` | `system:campus:view` | 全部校区健康 |
| POST | `/api/v1/queue/enroll/{offeringId}/join` | `academic:enrollment:add` | 领取排队票据 |
| GET | `/api/v1/queue/enroll/ticket/{ticketId}` | `academic:enrollment:add` | 查询排队状态 |
| GET | `/api/v1/my/profile` | `my:view` | 个人信息 |
| GET | `/api/v1/my/schedule` | `my:view` | 我的课表 |
| GET | `/api/v1/my/grades` | `my:view` | 我的成绩 |
| GET | `/api/v1/my/bills` | `my:view` | 我的账单 |
| POST | `/api/v1/my/bills/{id}/pay` | `my:pay` | 模拟缴费（幂等） |
| GET | `/api/v1/my/teaching/offerings` | `my:teach:view` | 教师当前校区开课（V1.1，可选） |
| GET | `/api/v1/integration/configs` | `system:integration:view` | M2 |
| PUT | `/api/v1/integration/configs/{id}` | `system:integration:edit` | M2 |
| POST | `/api/v1/open-api/library/ticket` | 票据签名 | V1 内部调用，M2 对外 |
| GET | `/api/v1/open-api/finance/bills` | app-key 签名 | M2 |

### 6.2 既有接口变更

- 登录/刷新响应新增 `campus`、`campuses`（可切换校区列表）、`dataScope`、`needChangePwd`。
- 所有 `GET` 接口补齐 `@RequirePermission`（含组织架构、教师 options）。
- 选课接口支持可选请求头 `Idempotency-Key`；启用排队时要求票据。
- 错误码新增：`409`（重复提交/维护只读）、`403`（校区维护中）、`429`（限流）、`503`（依赖不可用）。

---

## 7. 前端设计

### 7.1 目录新增

```
frontend/src/
├── api/campus.ts              校区管理 + 健康 + 切换
├── api/portal.ts              学生端 4 页
├── api/integration.ts         M2
├── components/CampusSwitch.vue
├── components/MaintenanceBanner.vue
├── layout/PortalLayout.vue    学生端布局（顶部 + 底部导航）
├── views/system/CampusList.vue
└── views/portal/
    ├── Schedule.vue
    ├── Grades.vue
    ├── Bills.vue
    └── Profile.vue
```

### 7.2 路由与守卫

- 新增 `/my` 路由组（`PortalLayout`），子路由：`schedule / grades / bills / profile`。
- `router.beforeEach` 增加角色分流：
  - `roles` 含 `STUDENT`：只允许 `/my/**` 与 `/login`，其他重定向 `/my/schedule`；
  - 非学生访问 `/my/**`：重定向 `/dashboard`；
  - 教职工沿用现有动态菜单。
- 动态路由仍由菜单生成；学生端菜单也来自后端菜单（`/my/*`），但不走管理端 Layout。
- 首页映射：`STUDENT → /my/schedule`，其他 → `/dashboard`。

### 7.3 状态与请求

- `stores/auth.ts` 新增 `campus`、`campuses`、`dataScope`、`switchCampus(code)`（调用 `/auth/me` 或专用接口刷新用户信息）；切换后清空动态路由并重新加载。`campuses.length > 1 || isAllScope` 时显示校区切换器。
- `api/http.ts`：新增对 `403`（维护中）、`409`（维护只读/重复提交）、`429`（限流）、`503`（依赖不可用）的提示；维护状态保留登录态，不强制登出。
- `layout/index.vue`：顶部增加校区切换器（仅 `ALL` 范围可见）与维护横幅。

### 7.4 页面设计

| 页面 | 关键内容 |
|---|---|
| 校区管理 | 表格 + 状态灯 + 新增/编辑弹窗（口令掩码）+ 测试连接 + 维护模式切换 + 健康面板 |
| 我的课表 | 按学期筛选，周视图/列表切换，缓存 5 分钟 |
| 我的成绩 | 按学期筛选，GPA/学分汇总，只读 |
| 我的账单 | 状态筛选、金额汇总、缴费确认（幂等） |
| 个人信息 | 基本信息、联系方式、修改密码入口 |

---

## 8. 配置项

```yaml
spring:
  data:
    redis:
      host: ${REDIS_HOST:localhost}
      port: ${REDIS_PORT:6379}
      password: ${REDIS_PASSWORD:}
      timeout: 2s
  datasource:
    dynamic:
      primary: central
      strict: false
      datasource:
        central:
          url: jdbc:mysql://${DB_HOST}:${DB_PORT}/campus_platform?...
          username: ${DB_USERNAME}
          password: ${DB_PASSWORD}
          hikari:
            maximum-pool-size: 25
            minimum-idle: 5

campus:
  cell:
    code: ${CELL_CODE:bj}                        # 实例所属 cell（V1 固定 bj）
    route-enabled: ${CELL_ROUTE_ENABLED:false}   # V1 网关直连；M2 打开校区路由
  cache:
    local:                                       # Caffeine L1 本地缓存
      enabled: true
      ttl-seconds: 3
      max-size: 20000
  db:
    expected-schema-version: 2.3.0
    mysql-url-template: jdbc:mysql://{host}:{port}/{db}?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai
    sqlserver-url-template: jdbc:sqlserver://{host}:{port};databaseName={db};encrypt=true;trustServerCertificate=false;loginTimeout=3
  multi-campus:
    enabled: ${CAMPUS_MULTI_ENABLED:false}   # V1 上线切 true
    default-campus: BJ
  tenant:
    enabled: ${TENANT_ENABLED:false}         # 外校接入（V3）时打开
    default-id: 1
    header: X-Tenant-Code
  security:
    config-secret: ${CAMPUS_CONFIG_SECRET:}  # Base64 32 字节
    cors-allowed-origins: ${CORS_ORIGINS:http://localhost:5173}
  queue:
    enroll:
      batch-size: 50
      interval-ms: 200
      ticket-ttl-seconds: 30
  rate-limit:
    login-per-minute: 5
    enroll-per-minute: 5
    write-per-minute: 30
```

新增依赖（pom）：

- `com.baomidou:dynamic-datasource-spring-boot3-starter`
- `spring-boot-starter-data-redis`
- `com.github.ben-manes.caffeine:caffeine`（本地缓存 L1）
- `spring-boot-starter-aop`
- `spring-boot-starter-actuator`
- `com.mysql:mysql-connector-j`（保留）
- `com.microsoft.sqlserver:mssql-jdbc`（新增，支持 SQL Server 2022）
- MQ（M2 引入）：`rocketmq-spring-boot-starter` 或 `spring-kafka`，业务侧通过统一事件接口投递，不直接依赖客户端

### 8.1 单库兼容模式

`campus.multi-campus.enabled=false` 时：

- 数据源只注册 `central`，`CampusRoutingInterceptor` 不切换；
- 学生端仍可用（数据在同一个库）；
- 现有 demo/H2 与测试无需改动即可运行。

---

## 9. 对现有代码的改造清单

| 文件 | 改造 |
|---|---|
| [pom.xml](../backend/pom.xml) | 新增 dynamic-datasource、redis、aop、actuator |
| [application.yml](../backend/src/main/resources/application.yml) | 中心库配置、Redis、campus.* 配置；JWT secret 去掉默认值兜底 |
| `application-mysql.yml` / `application-sqlserver.yml`（新增） | 本地/验收环境的方言专属连接配置 |
| [MybatisPlusConfig.java](../backend/src/main/java/com/campus/config/MybatisPlusConfig.java) | 注册 `databaseIdProvider`、分页方言；禁止写死 MySQL |
| [EduCourseMapper.java](../backend/src/main/java/com/campus/academic/mapper/EduCourseMapper.java#L47)、[HrTeacherMapper.java](../backend/src/main/java/com/campus/hr/mapper/HrTeacherMapper.java#L56)、[DormRoomMapper.java](../backend/src/main/java/com/campus/dorm/mapper/DormRoomMapper.java#L53) | 去掉 `LIMIT`，改 MP 分页 |
| [SysUserMapper.java](../backend/src/main/java/com/campus/system/mapper/SysUserMapper.java#L19)、[StuStudentMapper.java](../backend/src/main/java/com/campus/student/mapper/StuStudentMapper.java#L62)、[EduOfferingMapper.java](../backend/src/main/java/com/campus/academic/mapper/EduOfferingMapper.java#L58) | 去掉 `LIMIT`；行锁改 `DbDialect` |
| [FinBillMapper.java](../backend/src/main/java/com/campus/finance/mapper/FinBillMapper.java#L49) | `NOW()` 改为参数传入 |
| [JwtUtil.java](../backend/src/main/java/com/campus/security/JwtUtil.java) | access token 增加 tid/campus/st/sid/ds |
| [CurrentUser.java](../backend/src/main/java/com/campus/security/CurrentUser.java) | 增加校区、主体、数据范围 |
| [AuthInterceptor.java](../backend/src/main/java/com/campus/security/AuthInterceptor.java) | Redis 快照优先；权限取快照；异常码保持 401/403 |
| [AuthService.java](../backend/src/main/java/com/campus/auth/service/AuthService.java) | 组装主校区与全部校区映射；当前校区 subjectId；登录后写缓存；刷新时重建 |
| [WebConfig.java](../backend/src/main/java/com/campus/config/WebConfig.java) | 注册三个拦截器；CORS 白名单 |
| [SysUser.java](../backend/src/main/java/com/campus/system/entity/SysUser.java) | 增加 campusId/subjectType/subjectId/needChangePwd（主校区绑定缓存） |
| `system/entity/SysUserCampus`（新增） | 账号-校区映射实体（教师多校区任职、学生多校区就读） |
| `system/mapper/SysUserCampusMapper`（新增） | 映射查询：按用户、按校区 + 主体类型 |
| `campus/service/UserCampusService`（新增） | 映射加载、切换校验、当前校区 subjectId 解析 |
| [SysRole.java](../backend/src/main/java/com/campus/system/entity/SysRole.java) | 增加 dataScope |
| `SysUserMapper` / `SysRoleMapper` / `SysMenuMapper` | `@DS("central")`；补充按校区、主体查询 |
| [StudentService.java](../backend/src/main/java/com/campus/student/service/StudentService.java) | 删除校验补中心库引用；列表加数据范围 |
| [EnrollmentService.java](../backend/src/main/java/com/campus/academic/service/EnrollmentService.java) | 发票据校验、幂等、缓存失效 |
| [BillService.java](../backend/src/main/java/com/campus/finance/service/BillService.java) | 缴费写流水、幂等、缓存失效 |
| [DormAssignmentService.java](../backend/src/main/java/com/campus/dorm/service/DormAssignmentService.java) | 数据范围与幂等（可选） |
| [GlobalExceptionHandler.java](../backend/src/main/java/com/campus/common/GlobalExceptionHandler.java) | 增加 409/429/503 的兜底提示 |
| [router/index.ts](../frontend/src/router/index.ts) | 学生端路由 + 角色分流守卫 |
| [stores/auth.ts](../frontend/src/stores/auth.ts) | 校区、数据范围、切换校区 |
| [api/http.ts](../frontend/src/api/http.ts) | 409/429/503 处理 |
| [layout/index.vue](../frontend/src/layout/index.vue) | 校区切换器 + 维护横幅 |
| `infra/cache/LocalCacheConfig`、`CacheEvictListener`（新增） | Caffeine L1 缓存配置与 Redis 广播失效监听 |

新增文件按第 3 章包结构落地。

---

## 10. 实施批次

| 批次 | 内容 | 完成标志 |
|---|---|---|
| B0 | 设计评审、依赖与配置骨架、方言层骨架、双驱动、单库兼容开关 | 现有功能零回归；两种方言可建连接 |
| B1 | 中心库/校区库脚本（MySQL + SQL Server 双份）、迁移脚本、北京库初始化、统一学生账号与教师多校区映射 | 双库可启动；账号与映射齐全；两种方言均可初始化 |
| B2 | 动态数据源（按 `db_type` 选驱动与方言）、校区管理页、健康监控、维护拦截 | 页面可配置/测试/切换/只读；结构版本可见 |
| B3 | CurrentUser/JWT/AuthCache、统一账号与教师跨校区路由、角色与数据范围、学生端 4 页 | 权限矩阵与 SELF 校验通过；教师可切换任职校区且数据隔离 |
| B4 | Redis Cluster 接入、Caffeine 本地缓存与失效广播、限流 | 缓存命中率 ≥ 90%；限流生效；停 Redis 可降级查库 |
| B5 | 选课排队 + 压测（含 cell 标识与校区路由开关） | 单校区 1 万 QPS 无超卖，P95 达标；排队状态机正确 |
| B6 | 集成模块骨架、Outbox、票据接口桩、财务只读契约 | 单测覆盖事件与适配器；开放接口仅 GET |
| B7 | 收尾项（P0-3、组织架构页、安全三项、S2-9、脚本/README）+ 双数据库全量回归 | 回归清单在 MySQL 与 SQL Server 均全绿 |
| B8 | 租户预留：`tenant_id` 字段、`TenantContext/Resolver`、JWT `tid`、Redis key 前缀、`sys_tenant` 初始化 | 开关关闭时与 V1 行为零差异；打开后单租户跑通，伪造租户头返回 403 |

> B0/B1/B2 完成后即可让北京校区在新架构上跑通；B3-B5 决定“学生能不能用、高峰能不能用”；B6 只搭骨架，不联调。

**部署与维护约定**：

- 中心库（MySQL）随应用启动自动升级，升级前自动备份并写 `sys_schema_version`。
- 校区库（MySQL / SQL Server）升级由发布包脚本按厂商执行：备份 → 执行增量脚本 → 写入版本 → 健康检查 → 解除维护模式。
- 应用启动只做“版本校验”，版本不匹配时对应校区标记 `DEGRADED`，不自动 DDL。
- 每个版本发布前，MySQL 与 SQL Server 两套回归都必须通过；否则不允许合并。

---

## 11. 回归与验收

### 11.1 功能回归

1. 三种角色登录/登出/刷新；学生端只能看自己。
2. 统一账号：同一学号全校唯一；跨校区就读学生切换校区后数据正确。
3. 教师多校区：切换任职校区后课程、成绩、学生名单按当前校区隔离；无映射校区返回 403。
4. 学生档案 → 开课 → 选课 → 成绩 → 宿舍 → 账单全链路。
5. 校区管理：新增（测试连接）、编辑、启停、维护模式、健康面板。
6. 学生端 4 页数据正确；缴费幂等。
7. 删除保护：有引用数据的学生/教师/院系/房间。
8. 限流与排队：超限返回 429；排队状态机正确。
9. 财务只读：POST/PUT/DELETE 访问开放接口返回 405；GET 正常且无敏感字段。
10. 方言矩阵：同一套用例在 MySQL 8.0 与 SQL Server 2022 各执行一遍；行锁、分页、批量写入、迁移脚本专项通过。
11. 租户预留：`campus.tenant.enabled=false` 时接口与行为与改造前一致；打开后单租户可用，伪造 `X-Tenant-Code` 或篡改 JWT `tid` 返回 403。

### 11.2 非功能验收

| 项 | 标准 |
|---|---|
| 构建 | 后端 `mvn package`、前端 `npm run build` 通过 |
| 异构库 | MySQL 8.0 与 SQL Server 2022 均通过回归；结构版本一致；行锁/分页无差异缺陷 |
| 压测 | V1：单校区 1 万 QPS 选课，错误率 < 0.1%，P95 < 800ms；M2：5 万在线 / 7–8 万 QPS 全量压测达标 |
| 降级 | 停止 Redis：登录可降级查库；选课回退限流模式；页面提示明确 |
| 维护 | 只读模式：读正常、写 409；维护中：全部 403（仅超管可进）；其他校区不受影响 |
| 安全 | CORS 白名单、默认口令告警、JWT secret 启动校验 |

### 11.3 兼容性

- `multi-campus.enabled=false` 时与当前单库行为一致；
- 现有接口路径、响应结构、分页参数不变；
- 现有前端 12 页在 B0-B3 期间可继续使用，学生端为新增路由。

---

## 12. 风险与待确认

| 风险 | 应对 |
|---|---|
| 动态数据源热加载失败 | 保存前强制“测试连接”；失败不允许启用 |
| Redis 成为单点 | 降级查库 + 限流关闭 + 排队退化为限流；M2 Cluster + 主从 |
| 本地缓存与 Redis 不一致 | 写后广播失效 + TTL 兜底；关键写路径（选课/缴费）读主库 |
| cell 路由错误导致跨 cell 请求 | 网关按校区路由 + 应用校验 cell 归属；跨 cell 只读降级 |
| 7–8 万 QPS 下连接池与线程池打满 | 按 cell 核算池上限、池满快速失败、限流前置、压测找拐点 |
| MQ 重复消费/积压（M2） | 幂等消费 + 积压告警 + 死信队列；先非核心事件试点 |
| 数据范围遗漏 | 统一走 `DataScopeHelper` + 代码评审检查项 + 学生端接口专项测试 |
| 校区切换越权 | 双重校验（权限码 + dataScope）+ 审计 |
| 教师跨校区映射缺失/不一致 | 目标校区无法开课或录入成绩 | 建档强制绑定 + 每日巡检 + 明确提示 |
| 统一账号迁移遗漏 | 存在业务档案无账号，学生无法登录 | 迁移脚本比对档案与账号覆盖；缺失清单人工处理 |
| 财务只读接口暴露写方法 | 数据被反向修改 | 网关仅放行 GET；应用层 405 + 告警；契约测试 |
| 方言漂移/漏改 SQL | 某校区运行时报语法错误 | 存量清单逐项关闭；Mapper 评审检查项；双库集成测试 |
| SQL Server 行锁语义差异 | 并发下超卖或死锁 | `DbDialect` 统一生成锁语句；SQL Server 专项并发压测 |
| 驱动/数据库升级不兼容 | 连接失败或类型映射异常 | 锁定驱动版本矩阵；预发先验证；结构脚本双份评审 |
| 迁移数据不一致 | 迁移前后行数/校验和比对；旧库保留 7 天 |
| 前后端并行改动冲突 | 按批次提交，后端先合入、前端跟随；独立包减少冲突 |
| 租户预留引入隐式开销 | 每条 SQL 多一次判断、性能下降 | 开关关闭时零调用；只加字段不改索引前缀；压测对比开关前后 QPS |
| 租户上下文被绕过 | 跨租户越权 | 服务层强制注入、拦截器统一入口、专项越权用例、代码评审检查项 |

待确认项与 [architecture-v2.md](architecture-v2.md) 第 16.3 节一致：数据库版本、峰值指标、资源形态、学生初始密码、跨校区课表是否合并、学号是否全国唯一。
