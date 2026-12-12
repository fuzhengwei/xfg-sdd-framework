# AGENTS.md — AI 协作开发指南

> 本文件是 AI 编码助手（Agent）在本工程中工作的最高指导规范。
> AI 在执行任何开发任务前，必须先阅读并遵守本文件的约束。
> 配套的完整开发技能包位于 `docs/dev-ops/skills/xfg-ddd-skills/`，遇到分层设计、命名、设计模式落地问题时以其为最终依据。

---

## 1. 工程是什么

`xfg-sdd-framework` 是一套 DDD 六边形架构脚手架工程（Spring Boot 4.0.2 / JDK 17 / MyBatis 4.1.0），采用多模块 Maven 结构：

```
xfg-sdd-framework/
├── xfg-sdd-framework-api/             # API 契约层：对外接口定义、DTO、统一 Response
├── xfg-sdd-framework-types/           # 公共类型层：Constants、ResponseCode、AppException
├── xfg-sdd-framework-domain/          # 领域层：核心业务（唯一依赖 types，纯净无框架侵入）
├── xfg-sdd-framework-case/            # 编排层：跨领域用例编排（依赖 domain）
├── xfg-sdd-framework-trigger/         # 触发层：HTTP / MQ / Job 入站适配（依赖 api/case/domain/types）
├── xfg-sdd-framework-infrastructure/  # 基础设施层：仓储实现、DAO/PO、Redis、Gateway（依赖 domain）
├── xfg-sdd-framework-app/             # 启动模块：Application、config、mybatis mapper XML、application-*.yml
└── docs/dev-ops/                      # 部署配置与技能包（xfg-ddd-skills）
```

**依赖方向（已由各模块 pom.xml 验证，不可违反）：**

```
app ──→ trigger ──→ case ──→ domain ──→ types
  └──→ infrastructure ──→ domain（依赖倒置：domain 定义接口，infrastructure 实现）
```

- `domain` 是最内核：只依赖 `types`，**禁止**依赖 Spring Web、MyBatis、Redis 等任何基础设施技术。
- `infrastructure` 实现 domain 定义的 `adapter/port`、`adapter/repository` 接口。
- `trigger` 可以直接调 `case`（复杂业务）或直接调 `domain`（轻量业务）。

---

## 2. 硬性开发规范（AI 必须遵守）

### 2.1 Case 层（用例编排）

- 包名：`cases/`（不是 `case/`）
- 接口：`I{Xxx}CaseService`，定义在 `cases/` 根包
- 实现：`{Xxx}CaseService`，放在 `cases/{domain}/` 子包，**不加 Impl 后缀**
- 职责：编排多个领域服务、跨域流程串联；不直接操作 DAO / Repository 实现
- **复杂用例流程用 wrench 策略树节点编排（规范见 skills `references/case-layer.md`，参考 ai-mcp-gateway case 层实现），不手写流程**：
  - 抽象骨架 `cases/{domain}/Abstract{Xxx}CaseSupport.java`：
    `extends AbstractMultiThreadStrategyRouter<入参实体, Default{Xxx}CaseFactory.DynamicContext, 返回实体>`，
    统一持有各节点共用领域服务（protected @Resource）与空实现 `multiThread()`
  - 工厂 `cases/{domain}/factory/Default{Xxx}CaseFactory.java`（@Service）：
    `@Resource(name="{xxx}RootNode")` 注入根节点并提供 `strategyHandler()` 入口；
    内部静态类 `DynamicContext extends wrench tree.DynamicContext`
    （@Data @Builder @NoArgsConstructor @AllArgsConstructor @EqualsAndHashCode(callSuper=false)，承载跨节点中间产物）
  - 节点 `cases/{domain}/node/`：`@Service("{xxx}{Yyy}Node")`，
    `doApply()` 调用一个领域能力后 `return router(...)`；`get()` 返回下一节点；
    结束节点直接在 `doApply` 返回结果，`get()` 返回 `defaultStrategyHandler`
  - `{Xxx}CaseService` 只负责：`factory.strategyHandler()` 取入口 → 构建上下文
    （`DynamicContext.builder()...build()`）→ `apply()` 驱动 → 统一异常收口（AppException 原样抛出）
  - case 可依赖 domain 的仓储接口（domain 定义、infrastructure 实现）做查询装载
- **多用户隔离（必须）**：
  - 资源装载节点做归属校验（如 LoadModelConfigNode：配置 `userId` ≠ 请求 `userId` → 拒绝），
    禁止跨用户使用他人模型配置（apiKey 含费用与安全风险）
  - 会话是隔离边界：续聊时校验会话归属（不匹配统一返回"会话不存在"，不泄露存在性）
  - 会话内序号分配（queryMaxSeq + append）非原子：domain 侧用固定条带锁（64 把，
    `Math.floorMod(sessionId.hashCode(), 64)`）串行化同会话写入；DB 侧加
    `UNIQUE KEY uk_session_seq (session_id, seq)` 兜底
  - 每请求状态放 case 编排上下文（DynamicContext 实例），服务/工具/Port 保持无状态

### 2.2 Domain 层（按领域分包）

```
domain/{bounded-context}/
├── adapter/
│   ├── port/          # I{Xxx}Port —— 外部系统调用接口（防腐层）
│   └── repository/    # I{Xxx}Repository —— 数据持久化接口
├── model/
│   ├── aggregate/     # 聚合对象 XxxAggregate
│   ├── entity/        # 实体 XxxEntity、命令实体 XxxCommandEntity
│   └── valobj/        # 值对象 XxxVO、枚举 XxxEnumVO
└── service/
    ├── I{Xxx}Service.java
    └── {capability}/  # 能力子包（如 lock/、refund/、trial/、chat/）
        ├── {Xxx}Service.java
        ├── factory/   # 责任链/规则树工厂（如适用）
        └── filter|business|node/  # 过滤器/策略/树节点（如适用）
```

- 领域服务命名：接口 `I{Xxx}Service`，实现 `{Xxx}Service`（放能力子包，不加 Impl 后缀）
- Entity 使用 Lombok `@Data @Builder @AllArgsConstructor @NoArgsConstructor`
- EnumVO 可携带策略路由逻辑（抽象 `matches()` 方法 + 静态路由方法）
- **SPI 抽象类不进 model/**：工具/插件等 SPI 骨架类放对应能力子包（如 `service/tool/AbstractAgentTool.java`），
  抽象类命名必须加 `Abstract` 前缀；具体实现放 `service/{capability}/impl/` 子包
- **工具类注册零硬编码**：每个工具是独立的 Spring `@Component`（bean 名 = 工具名），
  工具箱通过构造器注入 `Map<String, AbstractAgentTool>` 自动收集；新增工具 = 新增一个实现类，不改任何清单
- **流式对话契约**：Port/领域服务增加 `stream(入参, Consumer<String> onDelta)` 重载——
  增量经回调外推（domain 不依赖 reactor），返回值仍为聚合后的完整实体（持久化契约一致）；对外用 SSE（trigger 层 SseEmitter）

### 2.3 Infrastructure 层

- Repository / Port 实现：**只能**放在 `adapter/repository/`、`adapter/port/`
- DAO 接口 `dao/I{Xxx}Dao.java`（`@Mapper` 注解、无 SQL 注解）；PO 对象 `dao/po/{Xxx}PO.java`
- Redis 操作放 `redis/`；HTTP/RPC 客户端放 `gateway/`（DTO 放 `gateway/dto/`）；Spring 配置放 `config/`
- **永远不要创建 `persistent` 包** —— 该包名在本架构中不存在，严格禁止
- Repository 实现中做 PO ↔ Entity 转换（手写 builder），枚举字段用 `XxxEnumVO.valueOf(code)` 恢复
- 缓存优先模式：先查 Redis → miss 再查 DAO → builder 转 Entity → 回写缓存
- 多表写入事务加在 Repository 实现方法上（`@Transactional`），不在 Case 层
- **配置数据流红线（配置与执行分离）**：外部资源（如 LLM 模型）的凭证与参数是领域数据，必须存库。
  调用链固定为：domain 定义仓储服务接口（`adapter/repository`）→ infrastructure 实现接口查库
  取得配置实体 → 配置实体随请求实体回传 domain → domain 编排时把它传给 Port → infrastructure 的
  Port 实现只消费传入配置执行外部调用。Port 实现内禁止注入 Dao/Repository 自行查库。
  参考实现：`IAgentModelConfigRepository` → `AiModelPort`（Spring AI 封装）

### 2.4 Trigger 层

- Controller 放 `trigger/http/`、MQ 监听放 `trigger/listener/`、定时任务放 `trigger/job/`
- 只做三件事：参数校验、调用 Case/Domain、封装响应；**禁止**写业务逻辑
- 响应统一使用 `cn.xiaofuge.ai.api.response.Response`，错误码用 `types` 的 `ResponseCode`

### 2.5 其他约定

- Mapper XML 统一放 `xfg-sdd-framework-app/src/main/resources/mybatis/mapper/`
- 应用配置放 `xfg-sdd-framework-app/src/main/resources/application-{dev,test,prod}.yml`，默认激活 `dev`（端口 8091）
- 通用配置类（线程池等）放 `app` 模块 `config/` 包

---

## 3. 设计模式标准（何时用什么）

AI 遇到以下业务信号时，必须按对应模式实现，**标准代码模板与真实工程参考路径**见
`docs/dev-ops/skills/xfg-ddd-skills/references/domain-patterns.md`（含速查表）：

| 业务信号 | 模式 |
|---------|------|
| 按状态/类型组合选择一种处理方式 | EnumVO 策略路由 + `Map<String, IXxx>` 注入 |
| 策略有公共依赖 | `AbstractXxxStrategy` 抽象基类（protected 依赖 + 模板方法） |
| 3 个以上顺序校验（无分支） | wrench 责任链（`LinkArmory` + 工厂 `@Bean` 组装 + 静态 `DynamicContext`） |
| 按规则模型路由到一种策略 | 自链式责任链（`ILogicChain` next/appendNext） |
| 规则分支运营可配置 | 数据库驱动规则树（`ILogicTreeNode` + `DefaultTreeFactory` + `DecisionTreeEngine`） |
| 树形逐级路由（代码写死） | StrategyHandler 决策树（`AbstractStrategyRouter`） |

**反模式警告**：简单查询/简单转换/简单状态更新不要套设计模式；Controller 出现 100+ 行业务逻辑、大量 if-else 时，应下沉 Domain 或建议创建 Case 层。

---

## 4. 新功能开发流程

1. **判断入口**：HTTP → Controller；MQ → Listener；定时 → Job
2. **判断编排**：跨领域 / 流程超过 3 步 / 需要事务 → 建 Case；否则 Trigger 直接调 Domain
3. **Domain 设计**：Entity/Aggregate/EnumVO → Service 接口与实现 → Repository/Port 接口
4. **Infrastructure 实现**：Repository 实现 + DAO/PO（+ Port 实现 + Gateway，如需）
5. **Trigger 接入**：Controller/Listener/Job + DTO 转换
6. **自检**：对照技能包 `SKILL.md` 中的"Domain 层设计自检清单"逐项检查

---

## 5. 构建与验证

```bash
# 构建（JDK 17）
export JAVA_HOME=/Users/fuzhengwei/Library/Java/JavaVirtualMachines/ms-17.0.15/Contents/Home
mvn clean package -DskipTests

# 启动验证（需本地 MySQL 127.0.0.1:3306，库 xfg_sdd_framework）
cd xfg-sdd-framework-app
java -jar target/xfg-sdd-framework-app.jar --spring.profiles.active=dev
# 验证：日志出现 "Started Application" 且 Tomcat 监听 8091
```

AI 完成功能开发后，必须至少执行一次 `mvn clean package -DskipTests` 确认编译通过；涉及启动链路的修改需做启动验证。

---

## 6. 代码风格

- 注释风格参考工程现有代码：类头 `@author xiaofuge`，关键逻辑中文注释
- 统一使用 `@Resource` 注入（不用 `@Autowired`）
- 日志使用 Lombok `@Slf4j`，关键节点 `log.info`（携带业务主键），异常 `log.error`（携带堆栈）
- 业务异常抛 `AppException`（types 模块定义），由 Trigger 层统一捕获转 Response

---

## 7. 技能包与参考工程

- **技能包**：`docs/dev-ops/skills/xfg-ddd-skills/`（SKILL.md 为入口，references/ 下有 17 篇专题文档）
- **IM Agent 对接技能包**：`docs/dev-ops/skills/im-agent-skills/SKILL.md`（外部 harness/Agent 接入本 IM 平台的完整协议指南）
- **模式参考工程**（只读学习，不修改）：
  - `~/coding/gitcode/KnowledgePlanet/group-buy-market/group-buy-market` —— 策略/责任链/决策树的标准落地
  - `~/coding/gitcode/KnowledgePlanet/big-market/big-market` —— 规则树引擎、缓存优先仓储的标准落地
  - `~/coding/gitcode/KnowledgePlanet/ai-mcp-gateway/ai-mcp-gateway` —— Port/Gateway 防腐层、事件驱动

---

## 8. IM 平台 Agent（Bot）对接

当任务涉及**外部 Agent / harness（deepseek-harness-java、deepseek-harness Rust 壳、dsh-java 等）接入本工程 IM 平台**时：
**必须先读** `docs/dev-ops/skills/im-agent-skills/SKILL.md`，按其中"对接六步"实现，要点速记：

1. **身份**：Bot 注册 `POST /api/v1/im/bot/register` 拿 `botToken`（仅返回一次，必须持久化）；
   WS 握手 `ws://host:8901/im/ws?botToken=xxx`，HTTP 兜底带 `X-Bot-Token` 头（AuthContext 双通道：userId/botId 互斥）。
2. **触发**：平台判策略（AT_MENTION = 内容含 @Bot名/@botId；BOT 发送的消息不参与判定——回声防护），
   命中先落库 `im_bot_trigger` 再尽力 WS 下发 `AGENT_TRIGGERED`（只带 conversationId+triggerSeq 信号，不带上下文）；
   Agent 自己拉增量组装上下文、调 LLM；触发事件按 `GET /bot/my/triggers?fromId=lastTriggerId` 补拉。
3. **可靠性**：推送仅加速、DB 是唯一事实——Agent 侧每会话持久化 lastProcessedSeq + 全局 lastTriggerId，
   上线/重连按 fromSeq 补消息、按 fromId 补触发事件（重复命中按 conversationId+triggerSeq 幂等去重）；
   WS 30s PING；发送幂等 reqId/clientReqId。
4. **外部应用联合登录（dsh-java 项目空间等）**：应用凭证 `X-App-Token`（`auth.open.app-token` 配置，
   为空则接口未启用）调 `POST /api/v1/auth/open/login-ticket` 为成员预置账号并换发一次性票据
   （120s 有效、读取即焚、同 username 幂等复用），前端凭 ticket 以 `loginType=ticket` 调
   `POST /api/v1/auth/login` 静默换令牌——换取的令牌与密码用户完全同构，IM 全能力可用。
5. **改动 IM 协议/接口时**：同步更新 `docs/dev-ops/skills/im-agent-skills/SKILL.md` 与设计文档 §6，保持"AI 读文档即可对接"的承诺成立。
