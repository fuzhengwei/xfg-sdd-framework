# 登录能力设计文档（Auth 登录域）

> 工程遵循 `AGENTS.md` / `docs/dev-ops/skills/xfg-ddd-skills` 规范，设计对齐 ruoyi-vue-pro 的登录能力全集，按 DDD 六边形架构落地。
> 状态：**待评审** · 版本 v1.0 · @author xiaofuge（风格）

---

## 1. 背景与目标

### 1.1 现状差距

当前工程 `AgentController` 的 userId 由前端直传，**无任何登录与鉴权能力**。对比 ruoyi-vue-pro（账号密码/短信/扫码/社交/OAuth2-SSO/注册/登出/refresh-token），本设计补齐登录域，并让 `agent` 域后续可接入真实用户身份。

### 1.2 设计目标

1. **功能对齐 ruoyi**：统一登录入口覆盖 4 种登录方式 + 注册 + 登出 + 双 Token 续期 + 用户信息。
2. **架构对齐 xfg-sdd-framework**：严格六边形分层，domain 零框架侵入，infrastructure 依赖倒置。
3. **严格设计模式**：登录方式 = 策略模式；登录流程 = wrench 策略树编排；都出自 AGENTS.md 第 3 节标准表，无自造模式。
4. **可插拔扩展**：短信渠道、社交平台全部经 Port 防腐层，新增渠道不改领域代码。

---

## 2. 功能范围

### 2.1 一期落地（本次实现）

| 能力 | 对齐 ruoyi 的接口 | 本设计接口 |
|------|-----------------|-----------|
| 注册 | `/system/auth/register` | `POST /api/v1/auth/register` |
| **统一登录入口** | `/login` + `/sms-login` 分立 | `POST /api/v1/auth/login`（`loginType` 字段路由，更贴合策略模式） |
| 短信验证码发送 | `/send-sms-code` | `POST /api/v1/auth/sms/send-code` |
| 登出 | `/logout` | `POST /api/v1/auth/logout`（需鉴权） |
| 刷新令牌 | `/refresh-token` | `POST /api/v1/auth/refresh-token`（旋转续期） |
| 用户信息 | `/get-permission-info` | `GET /api/v1/auth/user-info`（需鉴权） |
| **鉴权拦截器** | Spring Security + Token | 自研 `AuthTokenInterceptor`（JWT + Redis 登录态，不引 Spring Security 过滤器链） |

### 2.2 策略骨架预留（二期接入，本次只留 Port + 空实现）

| 能力 | 落点 | 说明 |
|------|------|------|
| 短信登录 | `SmsLoginStrategy` + `ISmsSendPort` | dev 用 `MockSmsSendPort`（验证码落日志），生产换阿里云/腾讯云实现 |
| 社交登录 | `SocialLoginStrategy` + `ISocialAuthPort` | 微信小程序 code2Session 等，防腐层隔离 OAuth 细节 |
| 扫码登录 | `QrCodeLoginStrategy` | Redis 票据轮询（`auth:qr:{ticket}`），骨架预留 |

> 不引入 AJ-Captcha 滑块验证码（无现成依赖，且登录失败已做 Redis 计数锁定兜底），列为后续可选增强。

---

## 3. 总体分层架构

严格遵循依赖方向（不可违反）：

```
app ──→ trigger ──→ case ──→ domain(auth) ──→ types
 └──→ infrastructure ──→ domain（依赖倒置：domain 定义接口，infrastructure 实现）
```

```
┌──────────────────────────── trigger ────────────────────────────┐
│ AuthController (/api/v1/auth/**)   AuthTokenInterceptor(鉴权)   │
└──────────────────────────────┬──────────────────────────────────┘
                               ▼
┌──────────────────────────── case ───────────────────────────────┐
│ AuthLoginCaseService → DefaultAuthLoginCaseFactory.strategyHandler()
│   RootNode → VerifyCredentialNode → CheckUserStatusNode
│            → IssueTokenNode → PersistLoginNode(结束)             │
└──────────────────────────────┬──────────────────────────────────┘
                               ▼
┌────────────────────────── domain/auth ──────────────────────────┐
│ service/login: LoginStrategyFactory                              │
│   ├─ PasswordLoginStrategy ├─ SmsLoginStrategy(预留)             │
│   ├─ SocialLoginStrategy(预留) └─ QrCodeLoginStrategy(预留)      │
│ service/token: TokenService (JWT签发/解析/旋转/登出)              │
│ adapter/port: ISmsSendPort / ISocialAuthPort                     │
│ adapter/repository: IUserRepository / IAuthTokenRepository       │
└──────────────────────────────┬──────────────────────────────────┘
                               ▼
┌──────────────────────── infrastructure ─────────────────────────┐
│ adapter/repository: UserRepository / AuthTokenRepository         │
│ adapter/port: MockSmsSendPort / MockSocialAuthPort               │
│ dao: IUserDao / IAuthLoginLogDao + po  redis: AuthTokenRedisDAO  │
└──────────────────────────────────────────────────────────────────┘
```

---

## 4. 领域模型设计（bounded context: `auth`）

### 4.1 包结构（严格按 AGENTS.md 2.2 节模板）

```
domain/auth/
├── adapter/
│   ├── port/
│   │   ├── ISmsSendPort.java                  # 短信发送防腐层
│   │   └── ISocialAuthPort.java               # 社交平台授权防腐层
│   └── repository/
│       ├── IUserRepository.java               # 用户聚合持久化接口
│       └── IAuthTokenRepository.java          # 令牌/登录态持久化接口
├── model/
│   ├── aggregate/
│   │   └── UserAggregate.java                 # 用户聚合根（账号+凭据+状态）
│   ├── entity/
│   │   ├── UserEntity.java                    # 用户实体（对外安全视图，不含密码）
│   │   ├── AuthTokenEntity.java               # 双令牌实体（accessToken/refreshToken/过期时间）
│   │   └── LoginCommandEntity.java            # 登录命令实体（loginType+凭据+userId+ip）
│   └── valobj/
│       ├── LoginTypeEnumVO.java               # 登录方式枚举（携带 matches() 策略路由）
│       └── UserStatusEnumVO.java              # NORMAL / DISABLED / LOCKED
└── service/
    ├── IAuthService.java
    ├── login/
    │   ├── AuthService.java                   # 领域服务实现
    │   ├── strategy/
    │   │   ├── AbstractLoginStrategy.java     # 抽象基类（模板方法）
    │   │   ├── PasswordLoginStrategy.java
    │   │   ├── SmsLoginStrategy.java          # 二期
    │   │   ├── SocialLoginStrategy.java       # 二期
    │   │   └── QrCodeLoginStrategy.java       # 二期
    │   └── factory/
    │       └── LoginStrategyFactory.java      # Map 注入自动收集
    └── token/
        └── TokenService.java                  # JWT + Redis 双令牌
```

### 4.2 关键模型说明

**LoginTypeEnumVO（策略路由核心，对齐 AGENTS.md「EnumVO 携带 matches()」）**

```java
public enum LoginTypeEnumVO {
    PASSWORD("password", "账号密码"),
    SMS("sms", "短信验证码"),
    SOCIAL_WECHAT("social_wechat", "微信社交登录"),
    QRCODE("qrcode", "扫码登录");

    private final String code;
    private final String desc;

    /** 静态路由：code → 枚举 */
    public static LoginTypeEnumVO matches(String code) { ... }
}
```

**UserAggregate（聚合根）**：`userId / username / password(仅域内可见) / phone / nickname / status(UserStatusEnumVO)`。对外输出统一转 `UserEntity`（剥离密码），杜绝凭据泄露。

**AuthTokenEntity**：`userId / accessToken / refreshToken / accessTokenExpire / refreshTokenExpire`。

### 4.3 领域服务

- `IAuthService.verifyIdentity(LoginCommandEntity): UserAggregate` —— 按登录方式路由策略、校验凭据、返回用户聚合
- `TokenService.issueToken(UserAggregate): AuthTokenEntity` —— 签发双令牌并写 Redis 登录态
- `TokenService.refreshToken(String refreshToken): AuthTokenEntity` —— 旋转续期（旧 refresh 作废）
- `TokenService.logout(String accessToken)` —— 删除登录态（支持踢下线语义）

---

## 5. 设计模式运用明细（对照 AGENTS.md 第 3 节标准表）

| 业务信号（本场景） | 标准表对应模式 | 本设计落点 |
|---|---|---|
| 按 loginType 选择一种校验方式 | **EnumVO 策略路由 + `Map<String, IXxx>` 注入** | `LoginTypeEnumVO.matches()` + `LoginStrategyFactory`（构造器注入 `Map<String, AbstractLoginStrategy>` 自动收集，新增登录方式 = 新增一个策略类，零清单改动） |
| 各登录策略有公共依赖（UserRepository / TokenService） | **`AbstractXxxStrategy` 抽象基类** | `AbstractLoginStrategy`：protected 持有公共依赖 + 模板方法 `verify()`（子类只实现凭据核验），公共的「失败计数锁定」「用户装载」收口在基类 |
| 登录主流程 5 步顺序编排（校验凭据→状态检查→签发令牌→写登录态→记日志） | **wrench 策略树 Node 编排**（case 层，参考 `cases/agent`） | 5 个 Node + `DefaultAuthLoginCaseFactory` + `DynamicContext`，见第 6 节 |
| 简单查询（user-info / refresh） | **反模式警告：不套模式** | `AuthService` 直接调 Repository，Controller 直调 Domain，不过树 |

> 遵守「工具类注册零硬编码」精神：策略工厂用 Spring Map 注入收集，与 `AbstractAgentTool` 的收集方式同源。

---

## 6. Case 层编排（wrench 策略树）

### 6.1 包结构（复刻 `cases/agent` 骨架）

```
cases/
├── IAuthLoginCaseService.java                  # cases 根包
└── auth/
    ├── AuthLoginCaseService.java               # 实现（无 Impl 后缀）
    ├── AbstractAuthLoginCaseSupport.java       # 骨架：extends AbstractMultiThreadStrategyRouter
    │                                           #   统一持有 protected @Resource TokenService / IUserRepository
    ├── factory/
    │   └── DefaultAuthLoginCaseFactory.java    # @Resource(name="authLoginRootNode") + strategyHandler()
    │                                           #   内部静态类 DynamicContext extends wrench DynamicContext
    └── node/
        ├── RootNode.java                       # @Service("authLoginRootNode")
        ├── VerifyCredentialNode.java           # 调 IAuthService.verifyIdentity（策略路由入口）
        ├── CheckUserStatusNode.java            # 状态 ≠ NORMAL → AppException(USER_DISABLED)
        ├── IssueTokenNode.java                 # TokenService.issueToken
        └── PersistLoginNode.java               # 写登录日志（结束节点，get() 返回 defaultStrategyHandler）
```

### 6.2 流程与 DynamicContext

```
LoginCommandEntity ──→ RootNode ──→ VerifyCredentialNode ──→ CheckUserStatusNode
                  ──→ IssueTokenNode ──→ PersistLoginNode ──→ AuthTokenEntity
```

`DynamicContext`（跨节点中间产物）：

```java
public static class DynamicContext extends cn.bugstack.wrench.design.framework.tree.DynamicContext {
    private UserAggregate user;          // VerifyCredentialNode 产出
    private AuthTokenEntity authToken;   // IssueTokenNode 产出
}
```

`AuthLoginCaseService` 只做：`factory.strategyHandler()` → `DynamicContext.builder()` → `apply()` → AppException 原样抛出。

---

## 7. API 设计（trigger/http）

统一前缀 `/api/v1/auth`，响应统一 `Response<T>`（api 模块），错误码走 `ResponseCode`。

| 方法 | 路径 | 鉴权 | 入参 | 出参 |
|------|------|------|------|------|
| POST | `/register` | 否 | `{username, password, nickname?}` | `{userId}` |
| POST | `/login` | 否 | `{loginType, username?, password?, phone?, smsCode?, socialCode?, qrTicket?}` | `{accessToken, refreshToken, expireIn, user:{userId,username,nickname}}` |
| POST | `/sms/send-code` | 否 | `{phone}` | — |
| POST | `/logout` | **是** | Header `Authorization` | — |
| POST | `/refresh-token` | 否 | `{refreshToken}` | 同登录出参 |
| GET | `/user-info` | **是** | Header `Authorization` | `{userId, username, nickname, status}` |

新增 api 模块 DTO：`AuthLoginRequestDTO / AuthLoginResponseDTO / AuthRegisterRequestDTO / AuthRefreshTokenRequestDTO / AuthUserInfoResponseDTO`。

**鉴权上下文**：`AuthTokenInterceptor` 解析 JWT → 校验 Redis 登录态 → `AuthContext(ThreadLocal)` 写入 userId，供拦截器内与后续 agent 域取用；请求结束必须 `remove()` 防泄漏。

---

## 8. 数据模型

### 8.1 MySQL（库 `xfg_sdd_framework`，建表 SQL 放 `docs/dev-ops/sql/`）

```sql
-- 用户表
CREATE TABLE `user` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` varchar(64) NOT NULL COMMENT '业务用户ID',
  `username` varchar(64) NOT NULL COMMENT '登录名',
  `password` varchar(100) DEFAULT NULL COMMENT 'BCrypt 密文',
  `phone` varchar(20) DEFAULT NULL,
  `nickname` varchar(64) DEFAULT NULL,
  `status` varchar(16) NOT NULL DEFAULT 'NORMAL' COMMENT 'NORMAL/DISABLED/LOCKED',
  `create_time` datetime NOT NULL,
  `update_time` datetime NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_username` (`username`),
  UNIQUE KEY `uk_user_id` (`user_id`),
  UNIQUE KEY `uk_phone` (`phone`)
) COMMENT '用户';

-- 登录日志表
CREATE TABLE `auth_login_log` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` varchar(64) DEFAULT NULL,
  `username` varchar(64) DEFAULT NULL,
  `login_type` varchar(32) NOT NULL,
  `ip` varchar(64) DEFAULT NULL,
  `status` varchar(16) NOT NULL COMMENT 'SUCCESS/FAIL',
  `fail_reason` varchar(128) DEFAULT NULL,
  `create_time` datetime NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_user_id` (`user_id`)
) COMMENT '登录日志';

-- 社交绑定表（二期启用）
CREATE TABLE `user_social_binding` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` varchar(64) NOT NULL,
  `platform` varchar(32) NOT NULL COMMENT 'WECHAT_MP/WECHAT_MINI...',
  `open_id` varchar(128) NOT NULL,
  `union_id` varchar(128) DEFAULT NULL,
  `create_time` datetime NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_platform_openid` (`platform`, `open_id`)
) COMMENT '社交账号绑定';
```

### 8.2 Redis Key 设计（infrastructure/redis/AuthTokenRedisDAO）

| Key | 值 | TTL | 用途 |
|-----|-----|-----|------|
| `auth:token:access:{userId}:{md5(token)}` | userId | 30min | 登录态（支持踢下线、多端在线） |
| `auth:token:refresh:{userId}:{md5(token)}` | userId | 7d | refresh 白名单（旋转：用后即删发新） |
| `auth:sms:code:{phone}` | 6位验证码 | 5min（60s 内防重发） | 短信验证码 |
| `auth:login:fail:{username}` | 失败次数 | 10min | ≥5 次锁定（`UserStatusEnumVO.LOCKED` 语义） |
| `auth:qr:{ticket}` | WAITING/SCANNED/CONFIRMED + userId | 5min | 扫码登录票据（二期） |

### 8.3 Token 设计（对齐 ruoyi「Token & Redis」+ 双令牌）

- **accessToken**：JWT（`java-jwt 4.4.0`，已在 dependencyManagement，HMAC256）。payload：`userId / loginType / iat / exp(30min)`。**无状态可验签**。
- **refreshToken**：`SecureRandom` 32 字节随机串（不透明 Token），Redis 白名单 7 天。**旋转续期**：每次刷新旧值作废、签发新对。
- **双保险**：拦截器先验 JWT 签名/过期（无 DB/Redis 命中即拒绝），再查 Redis 登录态（登出/踢下线立即失效）。
- **密钥配置**：`auth.jwt.secret` 放 yml，禁止硬编码；生产从环境变量注入。

---

## 9. 安全设计

1. **密码存储**：BCrypt（`spring-security-crypto` 单包，仅引入 `BCryptPasswordEncoder`，不引入 Spring Security 过滤器链——保持工程轻量，见评审决策点 ①）。
2. **登录防爆破**：失败计数 ≥5 锁 10min（Redis incr + TTL），锁定期间凭据校验直接拒绝。
3. **验证码防刷**：发送接口 60s 防重发、单手机号 5min 有效；一期 Mock 渠道不真发短信（验证码打日志，dev 可测）。
4. **多用户隔离（AGENTS.md 强制）**：登录态按 userId 隔离，`AuthContext` 供 agent 域资源归属校验（LoadModelConfigNode 的 userId 校验未来从 AuthContext 取，不再信前端传参）。
5. **异常语义**：统一 `AppException`，用户不存在/密码错误返回**同一文案**「账号或密码错误」，不泄露账号存在性。

---

## 10. 模块改动清单（文件级）

| 模块 | 新增 | 修改 |
|------|------|------|
| types | — | `ResponseCode` 增补 9 个 AUTH 错误码（1001~1010 段） |
| api | `AuthLoginRequestDTO`、`AuthLoginResponseDTO`、`AuthRegisterRequestDTO`、`AuthRefreshTokenRequestDTO`、`AuthUserInfoResponseDTO` | — |
| domain | `auth/` 全套（adapter 2 Port + 2 Repository / model 聚合 1+实体 3+值对象 2 / service 2 能力包 9 类） | — |
| case | `IAuthLoginCaseService`、`auth/`（Support + Service + Factory + 5 Node） | — |
| trigger | `http/AuthController`、`http/AuthTokenInterceptor` | — |
| infrastructure | `adapter/repository/UserRepository`、`AuthTokenRepository`、`adapter/port/sms/MockSmsSendPort`、`adapter/port/social/MockSocialAuthPort`、`dao/IUserDao`、`IAuthLoginLogDao` + 2 PO、`redis/AuthTokenRedisDAO` | — |
| app | `config/AuthTokenInterceptorConfig`、`mybatis/mapper/User_Mapper.xml`、`AuthLoginLog_Mapper.xml` | `application-dev.yml` 增 `auth:` 与 redis 配置 |
| docs/dev-ops | `mysql/sql/xfg_sdd_framework.sql` | — |

依赖新增：`java-jwt 4.4.0`（已在 dependencyManagement，无需改版本）、`spring-security-crypto`（评审决策点 ①）。

---

## 11. 配置新增（application-dev.yml）

```yaml
spring:
  data:
    redis:
      host: 127.0.0.1
      port: 6379

auth:
  jwt:
    secret: ${AUTH_JWT_SECRET:dev-only-secret-change-me}   # 生产走环境变量
    access-token-expire-minutes: 30
    refresh-token-expire-days: 7
  login:
    max-fail-count: 5
    lock-minutes: 10
```

---

## 12. 评审决策点（请你拍板）

| # | 决策点 | 方案 A（推荐） | 方案 B |
|---|--------|---------------|--------|
| ① | 密码哈希 | `spring-security-crypto` 单包 BCrypt（业界标准、单 jar 无过滤器链） | 纯 JDK PBKDF2（零新依赖，但需手写盐管理） |
| ② | 登录接口形态 | **统一 `/login` + `loginType` 路由**（贴合策略模式） | ruoyi 式分接口 `/login`、`/sms-login`… |
| ③ | Token 形态 | JWT(access) + 不透明 refresh + Redis 登录态（对齐 ruoyi 且支持踢下线） | 纯 Redis 不透明 token（更简单，但无自包含信息） |
| ④ | 一期范围 | 密码登录 + 注册 + 登出 + 刷新 + 用户信息 + 拦截器；短信/社交/扫码仅留骨架 | 全部四种登录方式一期做完（短信/社交需真实渠道配置，周期长） |
| ⑤ | userId 生成 | 业务 ID `user_id` 用 `SecureRandom` 12 位随机串（与库自增 id 解耦，对齐工程 userId 风格） | UUID |

---

## 13. 实施步骤（评审通过后执行）

1. **types**：ResponseCode 扩错误码 → **api**：5 个 DTO
2. **domain/auth**：EnumVO → Entity/Aggregate → Repository/Port 接口 → 策略模式（Abstract + Password + Factory）→ TokenService
3. **infrastructure**：DAO/PO + Mapper XML → Repository 实现（缓存优先）→ Mock Port → Redis DAO
4. **case**：Support + Factory + 5 Node（对照 `cases/agent` 逐行复刻骨架）
5. **trigger + app**：Controller + Interceptor + 拦截器注册 + yml
6. **SQL**：建表脚本
7. **自检**：对照 `SKILL.md` Domain 自检清单逐项检查
8. **验证**：`mvn clean package -DskipTests` 编译通过 → 启动 8091 → curl 全链路（注册→登录→带 token 调 user-info→refresh→logout 后 401）

### 验收标准

- 注册 → 密码登录 → 拿双 token → 鉴权访问 `/user-info` → `/refresh-token` 旋转 → `/logout` 后原 token 立即 401
- 密码错误 5 次 → 第 6 次返回锁定错误，10 分钟后自动解锁
- domain 模块编译产物不出现任何 Spring Web / MyBatis / Redis 依赖
- 新增一种登录方式仅需：1 个 EnumVO 值 + 1 个 Strategy 子类，其余零改动
