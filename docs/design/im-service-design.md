# IM 通用消息服务设计文档（im 域）

> 工程遵循 `AGENTS.md` / `docs/dev-ops/skills/xfg-ddd-skills` 规范。
> 定位：一套**协议优先**的通用 IM 消息服务——人类用户与外部 Agent Harness（如 deepseek-harness、deepseek-harness-java）均以"成员"身份接入同一对话协作。
> 状态：**待评审** · 版本 v1.0 · @author xiaofuge（风格）

---

## 1. 背景与目标

### 1.1 现状差距

当前工程的 `agent` 域提供"单用户 ↔ Agent"的会话能力（`AgentSession` / `AgentSessionMessage`），但：

1. **对话不可共享**：一次对话只有创建者一人可见，产品 / 研发 / 测试无法基于同一上下文协作。
2. **Agent 无法以参与者身份入群**：外部 harness（deepseek-harness 等）没有标准接入通道。
3. **无实时通道**：全链路 HTTP + SSE，没有服务端主动推送能力。
4. **无社交关系**：没有好友 / 组织概念，无法表达"授权分享给指定好友"。

### 1.2 设计目标

1. **协议优先，IM 是协议的第一个宿主**：平台不碰 LLM；Agent 只是一个 `type=BOT` 的成员，模型调用、prompt、工具全部留在 harness 侧。
2. **通用成员模型**：`member = { id, type: USER | BOT, name }`——消息信封只引用 sender，下游 UI 无需关心对面是人还是 Agent。
3. **Netty 承载实时通道**：封装在 `infrastructure/socket`，domain 零 Netty 侵入（依赖倒置）。
4. **严格对齐 xfg-ddd 分层**：domain 做 IM 能力（纯净），trigger 封装 HTTP 接口，case 用 wrench 策略树编排复杂用例。
5. **复用 auth 域**：用户身份、Token 签发直接复用 `auth` 域已有能力，im 域不重复造登录。

### 1.3 与 agent 域的边界

| 维度 | agent 域（已有） | im 域（本设计） |
|------|----------------|----------------|
| 职责 | 用户 ↔ 模型的会话与对话循环 | 多人消息协作与成员关系 |
| 上下文 | AgentSession（prompt / 工具 / 压缩） | Conversation（消息流 / 成员 / 权限） |
| 依赖关系 | 无 | **im 不依赖 agent**；对 Agent 的"触发"只发事件，不调用 |

两个域唯一的交点是"触发事件"：im 域按绑定配置发出 `AGENT_TRIGGERED` 事件，harness 自行处理并回消息。**im 域永远不知道 LLM 的存在。**

---

## 2. 功能范围

### 2.1 一期落地（本次实现）

| 能力 | 说明 | 入口 |
|------|------|------|
| 好友关系 | 申请 / 同意 / 拒绝 / 删除 / 好友列表 | HTTP |
| 会话管理 | 单聊 / 群聊 / Agent 会话的创建、邀请成员、成员列表 | HTTP |
| 消息能力 | 发送、按 seq 拉历史（游标分页）、服务端单调 seq | HTTP + WS |
| 实时通道 | Netty WebSocket：鉴权握手、心跳、上行指令、下行事件 | WS |
| Bot 注册 | 外部 harness 注册 Bot、领取 Bot Token | HTTP |
| Agent 绑定 | 会话绑定 Bot + 触发策略（@提及 / 手动） | HTTP |
| 在线推送 | 在线成员实时收消息；离线成员靠 seq 游标补拉 | WS |
| **网页版聊天客户端** | 微信式三栏布局，登录后加好友、单聊 / 群聊、实时收发 | `static/web/im/index.html` |

### 2.2 二期预留（本期只留骨架）

| 能力 | 落点 | 说明 |
|------|------|------|
| AUTO 自动触发 + 合并窗口防抖 | `TriggerPolicyEnumVO.AUTO` + `TriggerPolicyService` | 多人连发 2~3s 合并后触发一次 |
| Webhook 通知模式 | `IWebhookNotifyPort` | harness 不建长连，改 HTTP 回调 |
| 消息撤回 / 已读 / 表情回应 | `MessageStatusEnumVO` 扩展 | |
| 离线推送队列 | MQ Listener | 推送失败重投 |
| 协议 SDK（Java / TS） | 独立发布物 | 三方 harness 零成本对接 |

---

## 3. 总体分层架构

依赖方向（不可违反）：

```
app ──→ trigger ──→ case ──→ domain(im) ──→ types
 └──→ infrastructure ──→ domain（依赖倒置）
```

```text
┌────────────────────────── trigger（HTTP 入站） ──────────────────────────┐
│ ImFriendController  ImConversationController  ImMessageController        │
│ ImBotController（Bot 注册 / Agent 绑定）  ImWsTicketController            │
└───────────────────────────────────┬──────────────────────────────────────┘
                                    ▼
┌────────────────────────── case（wrench 策略树编排） ──────────────────────┐
│ ImMessageCaseService（发消息用例，流程 > 3 步 → case）                     │
│  RootNode → ValidateMemberNode → AppendMessageNode                       │
│           → DispatchNode（在线推送 + Agent 触发判定）→ 结束                │
└───────────────────────────────────┬──────────────────────────────────────┘
                                    ▼
┌────────────────────────── domain/im ──────────────────────────────────────┐
│ service/message: ImMessageService（seq 分配 / 消息组装 / 历史查询）        │
│ service/conversation: ImConversationService（会话 / 成员管理）             │
│ service/friend: ImFriendService（好友申请 / 同意 / 列表）                  │
│ service/bot: ImBotService（Bot 注册 / 绑定 / 触发策略判定）                │
│ service/socket: IImSocketService（socket 入站业务分发契约）                │
│ adapter/port:   IImPushPort（下行推送，infrastructure/netty 实现）         │
│ adapter/repository: IImFriendRepository / IImConversationRepository       │
│                     / IImMessageRepository / IImBotRepository             │
└───────────────────────────────────┬──────────────────────────────────────┘
                                    ▼
┌────────────────────────── infrastructure ────────────────────────────────┐
│ socket/（Netty 封装）：NettyImServer / ImWebSocketChannelHandler           │
│   / ImProtocolCodec / ImChannelManager / ImHandshakeAuthHandler           │
│ adapter/port: ImPushPortAdapter（实现 IImPushPort → ChannelManager）      │
│ adapter/repository: 各 Repository 实现 + DAO/PO                            │
└───────────────────────────────────────────────────────────────────────────┘
```

**关于 Netty 放在 infrastructure 的说明**：trigger 层入站适配的是"带业务语义的请求"（HTTP/MQ/Job）；Netty 属于**传输基础设施**（连接、编解码、心跳、粘拆包），与 Redis/DAO 同级。socket 入站分发不做任何业务逻辑，只把解码后的指令转调 domain 契约 `IImSocketService`——等价于 trigger 的"只做转发"角色，依赖方向合规（infrastructure → domain）。

---

## 4. 领域模型（domain/im）

### 4.1 包结构

```
domain/im/
├── adapter/
│   ├── port/
│   │   └── IImPushPort.java              # 下行推送防腐层（infrastructure netty 实现）
│   └── repository/
│       ├── IImFriendRepository.java
│       ├── IImConversationRepository.java
│       ├── IImMessageRepository.java
│       └── IImBotRepository.java
├── model/
│   ├── aggregate/
│   │   ├── ConversationAggregate.java    # 会话 + 成员集合
│   │   └── BotAggregate.java             # Bot + 绑定关系集合
│   ├── entity/
│   │   ├── MessageEntity.java            # conversationId / seq / sender / content / msgType
│   │   ├── MessageCommandEntity.java     # 发消息命令（含 clientReqId 幂等）
│   │   ├── ConversationCommandEntity.java
│   │   ├── FriendApplyCommandEntity.java
│   │   ├── BotRegisterCommandEntity.java
│   │   └── AgentBindingCommandEntity.java
│   └── valobj/
│       ├── MemberTypeEnumVO.java         # USER / BOT（含 matches() 策略路由）
│       ├── ConversationTypeEnumVO.java   # SINGLE / GROUP / AGENT
│       ├── MessageTypeEnumVO.java        # TEXT / IMAGE / FILE / SYSTEM
│       ├── TriggerPolicyEnumVO.java      # AT_MENTION / MANUAL / AUTO(预留)
│       ├── FriendStatusEnumVO.java       # PENDING / ACCEPTED / REJECTED / DELETED
│       └── MemberRoleEnumVO.java         # OWNER / ADMIN / MEMBER
└── service/
    ├── IImSocketService.java             # socket 入站业务分发契约（domain 定义）
    ├── message/
    │   └── ImMessageService.java         # seq 分配（条带锁 64 把 + DB uk 兜底）
    ├── conversation/ImConversationService.java
    ├── friend/ImFriendService.java
    └── bot/ImBotService.java             # Bot 注册 / Token 签发 / 绑定 / 触发判定
```

### 4.2 核心模型说明

**成员（Member）**——通用性的根基：

```java
// 统一成员标识，消息信封只引用它
MemberIdVO { String id; MemberTypeEnumVO type; }   // type: USER / BOT
```

- USER 的 id = auth 域 `userId`；BOT 的 id = `im_bot.bot_id`。
- `im_conversation_member` 同时容纳两种类型，权限逻辑（Owner/Admin/Member）对人 bot 一视同仁——bot 也可能被踢出会话。

**会话（ConversationAggregate）**——"对话即房间"：

- `SINGLE` 单聊：创建时生成 `pairKey = min(uid1,uid2) + "_" + max(uid1,uid2)`，DB 唯一键防重复建会话。
- `GROUP` 群聊：成员可邀请（需 Owner/Admin）。
- `AGENT` Agent 会话：发起人创建后授权给指定好友，并绑定 1..N 个 Bot——产品 / 研发 / 测试与 Agent 共享同一上下文。

**seq 分配（复用 AGENTS.md 2.1 既有模式）**：domain 侧固定条带锁 64 把（`Math.floorMod(conversationId.hashCode(), 64)`）串行化同会话写入；DB 侧 `UNIQUE KEY uk_conversation_seq (conversation_id, seq)` 兜底。seq 是排序、断线续传、增量同步的唯一依据。

### 4.3 领域服务接口（关键签名）

```java
public interface IImSocketService {
    /** netty 上行业务指令统一入口；实现内按 CommandType 分发到各领域服务 */
    SocketResponseEntity dispatch(SocketCommandEntity commandEntity);
}

public interface IImPushPort {
    /** 按成员推送下行事件；成员离线时静默返回（客户端靠 seq 补拉） */
    void push(MemberIdVO memberId, ImEventEntity eventEntity);
    /** 会话广播：向所有在线成员推送（排除发送者可选） */
    void broadcast(String conversationId, ImEventEntity eventEntity, Set<String> excludeChannelIds);
}
```

> 注意：`ImEventEntity` / `SocketCommandEntity` 等 socket 协议模型放 `model/entity/`，纯 POJO，不含 Netty 类型——**domain 全程零 Netty 侵入**。

---

## 5. 实时通道设计（infrastructure/socket）

### 5.1 包结构与职责

```
infrastructure/socket/
├── NettyImServer.java                # 生命周期：@PostConstruct 启动 / @PreDestroy 优雅关闭
├── config/NettyImServerConfig.java   # 端口 / 线程组 / 心跳参数（读 application.yml）
├── codec/ImProtocolCodec.java        # LengthFieldBasedFrameDecoder + JSON 编解码
├── handler/ImHandshakeAuthHandler.java   # 握手 URL 鉴权（ws-ticket / bot-token）
├── handler/ImHeartbeatHandler.java       # IdleStateHandler 读空闲 60s 断开
├── handler/ImWebSocketChannelHandler.java # 上行指令 → IImSocketService；下行写回
└── ImChannelManager.java             # channelId ↔ SessionContext 登记表 + 按成员路由
```

### 5.2 连接与鉴权

| 接入方 | 握手方式 | 凭证 |
|--------|---------|------|
| 人类用户 | `GET /im/ws?ticket=xxx` | HTTP 先调 `GET /api/v1/im/ws-ticket`（auth 鉴权）换取一次性 ticket；Redis `im:ws:ticket:{ticket}` → userId，60s TTL，用后即焚 |
| Bot（harness） | `GET /im/ws?botToken=xxx` | Bot 注册时签发的 Bot Token；Redis `im:bot:token:{token}` → botId |

握手成功后 `ImChannelManager` 登记：`channelId → SessionContext{ memberId, memberType, conversation 订阅集 }`，并回写 Redis 在线表 `im:online:{type}:{memberId}` → Set\<channelId\>（供 `IImPushPort` 实现 + HTTP 侧查询在线状态）。

### 5.3 线程与背压

- boss 1 线程 + worker N（CPU 核数 ×2）；业务分发切换到独立业务线程池（app 层 `config/` 定义），**Netty EventLoop 内禁止执行 DB / Redis 阻塞调用**。
- 单连接下行队列有界（`ChannelOutboundBuffer` 默认高水位保护），推送失败记 warn 并依赖 seq 补拉，不做应用层重传。

### 5.4 依赖补充（infrastructure/pom.xml）

```xml
<dependency>
    <groupId>io.netty</groupId>
    <artifactId>netty-all</artifactId>
    <version>4.1.115.Final</version>
</dependency>
```

---

## 6. 应用层协议（对 harness 的通用协议 v0）

### 6.1 帧格式

WebSocket Text Frame，UTF-8 JSON，外层信封统一：

```json
{
  "type": "MSG_SEND",
  "reqId": "c-9f8e-...",       // 客户端请求 ID，服务端幂等去重
  "payload": { }
}
```

### 6.2 上行指令（client → server）

| type | payload 要点 | 权限 |
|------|-------------|------|
| `MSG_SEND` | conversationId, msgType, content, replyTo | 会话可写成员 |
| `MSG_SYNC` | conversationId, lastSeq | 会话成员（断线补拉） |
| `CONV_SUBSCRIBE` / `CONV_UNSUBSCRIBE` | conversationId | 会话成员 |
| `PING` | clientTs | 任意 |

### 6.3 下行事件（server → client）

| type | payload 要点 |
|------|-------------|
| `MSG_CREATED` | MessageEntity（含服务端 seq） |
| `AGENT_TRIGGERED` | conversationId, botId, triggerMessage（发给对应 Bot 连接） |
| `MEMBER_JOINED` / `MEMBER_LEFT` | conversationId, memberId |
| `MSG_SYNC_DELTA` | 补拉返回的消息批次 |
| `PONG` / `ERROR` | 对应回执与错误码（复用 types `ResponseCode`） |

### 6.4 harness 对接时序（以 deepseek-harness 为例）

```text
1. POST /api/v1/im/bot/register        → 注册 Bot，拿 Bot Token（明文仅此一次，harness 持久化）
2. PUT  /api/v1/im/bot/bindings        → 会话绑定 Bot（triggerPolicy=AT_MENTION，绑定即入会）
3. WS   /im/ws?botToken=xxx            → 建立长连，订阅事件（30s PING 保活）
4. 平台命中触发策略 → 下发 AGENT_TRIGGERED（信号：conversationId + triggerSeq）
5. harness 增量补拉 GET /conversation/messages?fromSeq=<本地已处理seq>
   → 组装上下文 → 调 LLM → 产出回复
6. harness 以 Bot 身份发送（WS MSG_SEND 优先 / HTTP 兜底）→ 平台广播 MSG_CREATED
```

**Bot HTTP 双通道**（与 WS 同构，WS 断线时的完整兜底，三个接口均以 `X-Bot-Token` 请求头鉴权）：

| 接口 | 说明 |
|------|------|
| `POST /api/v1/im/message/send` | Bot 发消息（senderType=BOT，幂等键 clientReqId） |
| `GET /api/v1/im/conversation/messages?fromSeq=N` | Bot 拉历史/增量（成员校验含 BOT 类型） |
| `GET /api/v1/im/bot/my/bindings` | Bot 自查订阅面（断线重连恢复订阅用） |
| `GET /api/v1/im/bot/my/triggers?fromId=N` | Bot 按 id 游标增量补拉触发事件（升序，封顶 200/次） |

鉴权实现：`AuthTokenInterceptor` 双通道——`X-Bot-Token` 优先（SHA-256 比对 im_bot.token_hash，ACTIVE 才放行，botId 写入 AuthContext），否则回落 Bearer JWT；AuthContext.userId/botId 互斥，Controller 按 `AuthContext.getBotId()` 是否非空决定 senderType/memberType。

**可靠性契约（对接方必须实现）**：推送仅加速、DB 是唯一事实——
AGENT_TRIGGERED 只带信号不带上下文；harness 侧每会话持久化 lastProcessedSeq，上线/重连按 fromSeq 增量补拉（离线期间被 @ 的消息不丢）；**触发信号同样持久化于 `im_bot_trigger`（命中先落库再尽力推送，uk(bot_id, conversation_id, trigger_seq) 幂等），harness 持久化全局 lastTriggerId，上线/重连按 fromId 从 `/bot/my/triggers` 续拉**；WS 发送幂等 reqId、HTTP 幂等 clientReqId。

**回声防护**：触发判定只面向人类消息，`senderType=BOT` 的消息一律不参与判定（`ImBotService.triggerOnMessage` 入口短路）——AUTO 策略下 Bot 回复不会自触发死循环，多 Agent 同群也不会互相引爆。

**完整对接指南**（AI/开发者读完即可对接，含 curl 联调脚本与 Checklist）：`docs/dev-ops/skills/im-agent-skills/SKILL.md`。

**平台全程不感知 LLM**——这就是 harness 可插拔的原因：deepseek-harness（Rust）与 deepseek-harness-java（Java）只需实现上述 6 步的客户端协议即可，与平台技术栈无关。

### 6.5 富媒体消息协议（图片 / 文件 / 表情）

**消息类型扩展**：`msgType` 支持 `TEXT` / `IMAGE` / `FILE` / `SYSTEM`。表情（emoji）即 Unicode 文本，按 `TEXT` 传输，不做独立类型。

**content 约定**（消息流唯一事实，WS 与 HTTP 同构）：

| msgType | content 格式 | 示例 |
|---------|-------------|------|
| `TEXT` | 纯文本（可含 emoji） | `收到 👍` |
| `IMAGE` | JSON `{"url","name","size"}`；旧式纯 URL 文本按 URL 兜底 | `{"url":"/media/202612/ab.png","name":"截图.png","size":170532}` |
| `FILE` | JSON `{"url","name","size"}` | `{"url":"/media/202612/cd.sql","name":"表结构.sql","size":4111}` |

**媒体上传通道**（与消息编排解耦）：

```text
POST /api/v1/im/media/upload   (multipart: file，登录态必检)
→ Response.data = { url, name, size, mediaType }   // url 为相对路径 /media/{yyyyMM}/{uuid}.{ext}
→ 客户端将 URL 组装进 content，按 IMAGE/FILE 走既有 MSG_SEND（WS 优先 / HTTP 兜底）
```

安全与存储约束：
- 扩展名黑名单拒绝可执行/脚本（exe/bat/sh/dll/jsp/php/py 等）；图片白名单 jpg/jpeg/png/gif/webp
- 双上限：图片 10MB、文件 50MB（与 `spring.servlet.multipart` 全局上限对齐）
- 落盘 `im.media.dir`（默认 `~/data/im-media`），按月分目录 + UUID 重命名防重名与路径穿越；原始文件名清洗后仅作展示
- 访问：`/media/**` 经 `ImMediaConfig` 以 `file:` 协议只读静态映射，浏览器直接 GET 渲染，平台不做媒体代理

---

## 7. Case 层编排（发消息用例）

发消息 = 校验成员 → 落库分配 seq → 在线推送 → Agent 触发判定，共 4 步且含跨能力编排，按 AGENTS.md 2.1 建 case + wrench 策略树：

```
cases/im/
├── IImCaseService.java                     # 接口放 cases/ 根包
├── ImMessageCaseService.java               # 实现，不加 Impl 后缀
├── AbstractImMessageCaseSupport.java       # extends AbstractMultiThreadStrategyRouter
│                                           #   统一持有 protected @Resource 领域服务
├── factory/DefaultImCaseFactory.java       # @Service；@Resource(name="imMessageRootNode")
│                                           #   提供 strategyHandler() 入口 + DynamicContext
└── node/
    ├── ImValidateMemberNode.java           # 会话存在性 + 成员可写校验（不泄露存在性）
    ├── ImAppendMessageNode.java            # 调 ImMessageService 追加消息、分配 seq（幂等：reqId 去重）
    └── ImDispatchNode.java                 # IImPushPort.broadcast + ImBotService 触发判定
                                            #   （结束节点：doApply 返回结果，get() 返回 defaultStrategyHandler）
```

- 上下文 `DynamicContext` 承载：命令实体、校验出的会话聚合、已落库的 MessageEntity。
- **Agent 触发判定归平台**：`TriggerPolicyEnumVO.matches(content, policy)`（EnumVO 携带策略路由逻辑）判定是否命中 @提及；AUTO 的合并窗口在二期实现。
- 好友 / 会话管理等简单用例（≤3 步）：trigger 直调 domain，不建 case。

---

## 8. Trigger 层接口（HTTP）

统一前缀 `/api/v1/im/**`，全部经 auth 域 `AuthTokenInterceptor` 鉴权（Bot 管理接口用 Bot Token 另行校验）：

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/im/ws-ticket` | 换取一次性 WS 握手 ticket |
| POST | `/im/friend/apply` | 好友申请 |
| POST | `/im/friend/handle` | 同意 / 拒绝 |
| GET | `/im/friend/list` | 好友列表 |
| GET | `/im/user/search` | 按用户名 / 昵称 / 社交平台 login（GitHub 用户名）模糊搜索用户（网页端"加好友"入口） |
| POST | `/im/conversation/create` | 建会话（SINGLE / GROUP / AGENT） |
| POST | `/im/conversation/invite` | 邀请成员（即"授权分享"） |
| GET | `/im/conversation/list` | 我的会话列表 |
| GET | `/im/conversation/messages` | 历史消息（seq 游标分页） |
| POST | `/im/message/send` | HTTP 发消息兜底（与 WS 等价，复用同一 case） |
| POST | `/im/bot/register` | 注册 Bot → 返回 Bot Token |
| PUT | `/im/bot/bindings` | 会话绑定 Bot + 触发策略 |
| GET | `/im/bot/online` | Bot / 用户在线状态查询 |

Controller 只做参数校验 + DTO 转换 + 调 case/domain + `Response` 封装，禁止业务逻辑。

---

## 9. 数据模型（MySQL，库 xfg_sdd_framework）

> 实现修订：会话 / 好友 / Bot 等业务主键采用 `VARCHAR(64)` 字符串（domain 生成 UUID 前缀 ID），与工程既有风格（sessionId / orderNo）一致；`im_message.seq` 仍为 BIGINT。建表脚本见 `docs/dev-ops/mysql/sql/im_tables.sql`。

```sql
CREATE TABLE im_friend (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT NOT NULL COMMENT '发起方',
  friend_id BIGINT NOT NULL COMMENT '接收方',
  status VARCHAR(16) NOT NULL COMMENT 'PENDING/ACCEPTED/REJECTED/DELETED',
  apply_note VARCHAR(128) DEFAULT NULL,
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE KEY uk_user_friend (user_id, friend_id)
) COMMENT 'IM 好友关系';

CREATE TABLE im_conversation (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  type VARCHAR(16) NOT NULL COMMENT 'SINGLE/GROUP/AGENT',
  name VARCHAR(64) DEFAULT NULL,
  owner_id BIGINT NOT NULL COMMENT '发起人（USER）',
  pair_key VARCHAR(128) DEFAULT NULL COMMENT '单聊去重键 min_max，群聊为 NULL',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uk_pair (pair_key)
) COMMENT 'IM 会话房间';

CREATE TABLE im_conversation_member (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  conversation_id BIGINT NOT NULL,
  member_id VARCHAR(64) NOT NULL COMMENT 'USER=userId / BOT=botId',
  member_type VARCHAR(8) NOT NULL COMMENT 'USER/BOT',
  role VARCHAR(16) NOT NULL DEFAULT 'MEMBER' COMMENT 'OWNER/ADMIN/MEMBER',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uk_conv_member (conversation_id, member_id, member_type)
) COMMENT '会话成员（人与 Bot 一视同仁）';

CREATE TABLE im_message (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  conversation_id BIGINT NOT NULL,
  seq BIGINT NOT NULL COMMENT '会话内单调递增，唯一事实序号',
  sender_id VARCHAR(64) NOT NULL,
  sender_type VARCHAR(8) NOT NULL COMMENT 'USER/BOT',
  msg_type VARCHAR(16) NOT NULL DEFAULT 'TEXT',
  content TEXT NOT NULL,
  reply_to_seq BIGINT DEFAULT NULL,
  req_id VARCHAR(64) DEFAULT NULL COMMENT '幂等键',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uk_conversation_seq (conversation_id, seq),
  UNIQUE KEY uk_req_id (conversation_id, req_id),
  KEY idx_conv_seq (conversation_id, seq)
) COMMENT 'IM 消息流（唯一事实来源）';

CREATE TABLE im_bot (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  bot_id VARCHAR(64) NOT NULL COMMENT '对外 Bot 标识',
  owner_user_id BIGINT NOT NULL COMMENT '注册人',
  name VARCHAR(64) NOT NULL,
  bot_token VARCHAR(128) NOT NULL COMMENT 'WS 握手凭证（存哈希）',
  endpoint_desc VARCHAR(128) DEFAULT NULL COMMENT '来源 harness 标注（如 deepseek-harness）',
  status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uk_bot_id (bot_id)
) COMMENT 'Bot 注册表（外部 harness 接入身份）';

CREATE TABLE im_agent_binding (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  conversation_id BIGINT NOT NULL,
  bot_id VARCHAR(64) NOT NULL,
  trigger_policy VARCHAR(16) NOT NULL DEFAULT 'AT_MENTION' COMMENT 'AT_MENTION/MANUAL/AUTO',
  status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uk_conv_bot (conversation_id, bot_id)
) COMMENT '会话与 Bot 的绑定及触发策略';
```

Mapper XML 放 `xfg-sdd-framework-app/src/main/resources/mybatis/mapper/`（`ImXxxDao.xml`）。

---

## 10. 网页版聊天客户端（`static/web/im/index.html`）

### 10.1 定位与技术约定

给 im 域配一个**微信桌面版式**的网页客户端，作为协议的参考实现与日常入口。沿用工程既有前端实践（对齐 `vshop-frontend-design.md`）：

- **单文件 SPA**：原生 JS + 手写 CSS，零 CDN 依赖；`display` 切视图，无路由库
- **登录复用 auth 域**：弹窗登录，`GET /api/v1/auth/methods` 驱动 Tab 渲染（password / sms / qrcode / social_github）；token 存 `localStorage.im_token`，请求头 `Authorization: Bearer <token>`，401 自动弹登录框
- **GitHub 联合登录（授权即注册）**：登录框内置 GitHub 按钮 → `GET /api/v1/auth/social-auth-url?platform=social_github` 取授权地址，前端将服务端随机 state **替换**为页面标识 `im`（回调按白名单路由落地 `/web/im/index.html`，AuthController `SOCIAL_FRONTEND_PAGES`）；回调带 `platform/socialCode` 回本页自动 `POST /login {loginType:social_github, socialCode}` 换令牌。**未注册用户无需先建号**——`AbstractSocialLoginStrategy` 对未绑定身份自动注册（用户名 `gh_` + openId 摘要、昵称取 GitHub login、**头像取 GitHub avatar_url**、随机密码）并建立绑定，授权即登录即注册；已绑定用户每次登录同步最新 GitHub 头像（`IUserRepository.updateAvatar`，平台未返回头像时不覆盖自定义头像）
- **位置**：`xfg-sdd-framework-app/src/main/resources/static/web/im/index.html`，与商城页互相独立

### 10.2 三栏布局（微信桌面版式）

```text
┌──────┬──────────────┬──────────────────────────────┐
│ 导航 │  会话列表     │  聊天窗                       │
│ 56px │  260px       │  自适应                        │
│      │              │                               │
│ 头像 │  搜索框       │  会话名 + 成员数 / Bot 徽章     │
│ ──── │  会话卡片[]   │  ────────────────────────     │
│ 会话 │  (头像/名称/  │  消息流（气泡，seq 排序）        │
│ 联系人│   最后一条/  │  @提及 chips（Bot 自动补全）    │
│ 设置 │   未读角标)   │  输入框 + 发送                  │
└──────┴──────────────┴──────────────────────────────┘
```

### 10.3 视图划分

| 视图 | 内容 | 调用接口 / 事件 |
|------|------|----------------|
| **登录浮层** | auth 域方式驱动；登录成功 → 换 ws-ticket → 建立 WS | `/auth/methods`、`/auth/login`、`GET /im/ws-ticket` |
| **会话列表** | 会话卡片（头像/名称/最后一条摘要/时间/未读角标）；单聊头像=对方、群聊=聚合字、Agent 会话=机器人角标 | `GET /im/conversation/list` |
| **聊天窗** | 消息气泡流（seq 排序，自己右侧/对方左侧/系统居中灰条，Bot 消息带机器名徽章）；进入时拉历史，向上滚动按 seq 游标翻页；顶部显示成员数与在线状态 | `GET /im/conversation/messages`、`MSG_CREATED` |
| **发送** | 输入框回车/按钮发送，`reqId` 本地幂等，发送中/失败态气泡可重发；首选 WS `MSG_SEND`，WS 不可用时 HTTP 兜底 | WS `MSG_SEND` / `POST /im/message/send` |
| **联系人** | 好友分组列表（双向 ACCEPTED 按好友维度去重）、搜索用户加好友（结果展示账号+ID，可区分同名账号）、收到的申请（同意/拒绝）、删除好友；「我的账号」卡片在添加好友弹窗与资料弹窗（点左下角头像）中展示昵称 / 账号 / userId 并支持一键复制——解决 GitHub 自动注册用户（gh_ 前缀随机账号）不知道自己 ID、对方无法搜索加好友的问题 | `/im/user/search`、`/im/friend/apply|handle|list` |
| **发起会话** | 选单个好友建单聊；多选建群聊；AGENT 会话创建后进入"授权面板"勾选好友邀请，并绑定已注册的 Bot | `POST /im/conversation/create`、`/im/conversation/invite` |
| **设置** | 个人信息展示；Bot 在线状态查看 | `GET /im/bot/online` |

### 10.4 实时链路（前端 WS 管理）

```text
登录成功 → GET /im/ws-ticket → new WebSocket("ws(s)://host/im/ws?ticket=xxx")
  ├─ 心跳：每 30s 上行 PING，PONG 超时 3 次判定假死 → 主动重连
  ├─ 断线重连：指数退避（1s/2s/4s/…上限 30s）；重连成功 → 对每个会话上行
  │   MSG_SYNC{lastSeq=本地游标} 补拉增量 → 渲染 MSG_SYNC_DELTA 并更新游标
  ├─ 本地游标：localStorage.im_read_seq_{conversationId}，兼做未读角标来源
  │   （未读 = 服务端 lastSeq − 本地游标，点开会话后置为当前 lastSeq）
  └─ CONV_SUBSCRIBE：打开过的会话都订阅，保证多会话并行收消息
```

- **收消息**：`MSG_CREATED` 到达 → 追加气泡、更新会话列表摘要、非当前会话累加未读、标题闪烁提醒（可选音效）。
- **收系统事件**：`MEMBER_JOINED/LEFT` 渲染居中系统条；`ERROR` 统一 Toast（复用 vshop Toast 组件样式）。
- **Agent 会话**：输入 `@` 弹出本会话 Bot 自动补全 chips；选中后内容即满足 `AT_MENTION` 触发策略，Agent 回复与普通消息同样渲染，仅徽章不同。

### 10.5 视觉规范

延续工程亮色体系，做「微信式」克制变体：底色 `#f2f3f7` / 三栏白卡 / 发丝线 `#e5e7ee`；主色沿用靛蓝 `#4353ff`（选中态、发送按钮）；气泡底色——自己 `#d6e2ff` 系、对方 `#ffffff` 带 1px 边、系统条透明灰；**头像统一方形圆角**（`border-radius: 26%`，CSS 渐变占位按昵称取色，Bot 加"AI"角标）。组件清单：导航栏、会话卡、气泡、@chips、授权勾选面板、好友申请卡、Toast、空态、骨架屏，以及富媒体组件——输入区工具栏（表情/图片/文件）、表情面板（8 列网格浮层）、图片气泡（圆角 + 点击灯箱放大）、文件卡片（图标 + 文件名 + 大小 + 下载）。

---

## 11. 分期落地计划

| 阶段 | 交付 | 验证标准 |
|------|------|---------|
| P1 领域内核 | domain/im 全量 + Repository 实现 + SQL | 两个用户经 HTTP 完成好友 → 建群 → 互发消息（轮询拉取） |
| P2 实时通道 | infrastructure/socket + IImPushPort + ws-ticket | 两浏览器 WS 在线，一方发消息另一方实时收到 |
| P3 case 编排 | ImMessageCaseService wrench 树 + 触发判定 | @提及命中后 AGENT_TRIGGERED 精确投递到 Bot 连接 |
| P4 网页客户端 | `static/web/im/index.html` 微信式三栏 SPA | 登录 → 加好友 → 建会话 → 实时聊天，断线重连后补拉不丢消息 |
| P5 harness 联调 | deepseek-harness / deepseek-harness-java 以 Bot 入房 | 产品、研发、测试 + Agent 在同一会话协作，Agent 回复全员可见，网页端正常渲染 Bot 消息 |
| P6 协议固化 | 协议文档 v1 + Java SDK | 第三方 harness 不问平台实现细节即可对接 |

---

## 12. 设计自检清单（对照 xfg-ddd-skills）

- [x] domain 零框架侵入：无 Netty / Spring Web / MyBatis 类型；socket 协议实体为纯 POJO
- [x] 依赖倒置：`IImPushPort` 由 domain 定义、`ImPushPortAdapter` 在 `infrastructure/adapter/port/` 实现
- [x] Repository 实现只在 `adapter/repository/`，PO↔Entity 手写 builder，事务加在 Repository 方法上
- [x] 无 `persistent` 包；DAO `I{Xxx}Dao` + PO `{Xxx}PO`；Mapper XML 在 app 模块
- [x] 复杂用例（发消息）走 case wrench 策略树，节点粒度 = 一个领域能力；简单用例不套模式
- [x] 多用户隔离：会话成员校验不泄露存在性；seq 条带锁 64 把 + DB `uk` 兜底（复用既有模式）
- [x] 配置数据流红线：Bot Token 属领域数据存库，经 Repository 实体回传，Port 只消费不查库
- [x] 触发层无业务逻辑；响应统一 `Response`；异常 `AppException` 由 Trigger 收口
