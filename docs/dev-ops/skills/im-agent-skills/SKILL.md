# SKILL.md — IM 平台 Agent（Bot）对接指南

> 本文档面向**任何技术栈**的外部 Agent（deepseek-harness-java / deepseek-harness Rust 壳 / dsh-java / 任意 LLM 应用），
> 目标是：AI 助手读完本文即可独立完成与本 IM 平台的对接开发，无需阅读平台源码。
> 平台协议版本 v1（2026-12）。协议完整设计见 `docs/design/im-service-design.md` §6。

---

## 1. 一句话理解架构

```
┌──────────────────┐        ┌─────────────────────────────┐
│  你的 Agent       │        │  IM 平台 (xfg-sdd-framework) │
│  (harness)       │ ◄─────►│  HTTP 8091 + WebSocket 8901  │
│  自管 LLM/推理    │  协议   │  不感知 LLM，只管消息/成员/触发 │
└──────────────────┘        └─────────────────────────────┘
```

- **平台不感知 LLM**：推理、上下文组装、模型配置全部归 Agent 侧。
- **触发判定归平台**：消息是否 @Bot、触发策略（AT_MENTION/MANUAL/AUTO）由平台判定，命中才推 `AGENT_TRIGGERED`。
- **Bot 是一等成员**：绑定会话时自动入会，与人类成员收发消息权限一致。

## 2. 接入身份模型（双通道）

| 通道 | 凭证 | 用途 |
|------|------|------|
| WebSocket 长连 | `botToken`（握手 URL 参数） | 实时收事件（AGENT_TRIGGERED / MSG_CREATED）、实时发消息 |
| HTTP 兜底 | `X-Bot-Token` 请求头 | WS 断线时发消息、拉历史、查绑定；任何 HTTP 客户端可用 |

- `botToken` 在 `POST /bot/register` 响应中出现**且仅此一次**，Agent 侧必须持久化保存（平台只存 SHA-256 摘要，丢了只能重新注册）。
- 人类用户走 `Authorization: Bearer <JWT>`，与 Bot 通道互斥。

## 3. 对接六步（标准流程）

```text
① 注册 Bot（需要有人类账号登录态操作一次）
   POST /api/v1/im/bot/register        { "name": "翻译Bot", "endpointDesc": "dsh-java" }
   → Response.data = { botId: "bot_xxxxxx", botToken: "imbt_xxx..." }
   ※ 操作者 = Bot 的 owner；Bot 名称即后续 @提及 的触发词之一

② 绑定到会话（需要会话 OWNER/ADMIN 的人类账号操作）
   PUT /api/v1/im/bot/bindings         { "conversationId": "conv_xxx", "botId": "bot_xxx", "triggerPolicy": "AT_MENTION" }
   → 绑定成功后 Bot 自动成为会话成员（可收可发）

③ Bot 自查订阅面（X-Bot-Token，断线重连后恢复用）
   GET /api/v1/im/bot/my/bindings      Header: X-Bot-Token: imbt_xxx
   → Response.data = [ { conversationId, botId, triggerPolicy, status } ]

④ 建立 WebSocket 长连
   ws://<host>:8901/im/ws?botToken=imbt_xxx
   （网关默认 8901；生产建议经 Nginx wss 反代 → wss://host/im/ws?botToken=xxx）

⑤ 事件循环：收 AGENT_TRIGGERED → 组装上下文 → 调 LLM → 回复
⑥ 发送回复（WS 优先，HTTP 兜底）
```

## 4. WebSocket 协议（端口 8901）

### 4.1 帧格式

WebSocket **Text Frame**，UTF-8 JSON，统一信封：

```json
{ "type": "MSG_SEND", "reqId": "c-9f8e-...", "payload": { ... } }
```

`reqId` 客户端生成（UUID 即可），服务端幂等去重——**重发同一 reqId 不会产生重复消息**。

### 4.2 上行指令（Agent → 平台）

| type | payload | 说明 |
|------|---------|------|
| `MSG_SEND` | `{ conversationId, msgType, content, clientReqId }` | 发消息；msgType: `TEXT`/`IMAGE`/`FILE` |
| `MSG_SYNC` | `{ conversationId, lastSeq }` | 断线补拉，返回 `MSG_SYNC_DELTA` |
| `CONV_SUBSCRIBE` | `{ conversationId }` | 订阅会话事件流 |
| `CONV_UNSUBSCRIBE` | `{ conversationId }` | 退订 |
| `PING` | `{ clientTs }` | 心跳，**30s 一次**，服务端回 `PONG`；超时判假死断连 |

### 4.3 下行事件（平台 → Agent）

| type | payload | 说明 |
|------|---------|------|
| `AGENT_TRIGGERED` | `{ conversationId, botId, triggerSeq, triggerMessage }` | **触发信号**：命中触发策略时下发 |
| `MSG_CREATED` | MessageVO（含服务端 `seq`） | 会话新消息（含 Bot 自己发的回执） |
| `MSG_SYNC_DELTA` | 消息批次 | MSG_SYNC 补拉结果 |
| `PONG` / `ERROR` | 回执 / 错误码 | 心跳与错误 |

**关键约定**：`AGENT_TRIGGERED` 只带触发信号（conversationId + triggerSeq），**不带上下文**。
Agent 收到后应：`GET /messages?fromSeq=<本地已处理seq>` 拉取增量 → 组装对话历史 → 调 LLM → 回复。

**触发信号已持久化（可补拉）**：每次命中策略，平台先落库触发事件（`im_bot_trigger`，id 全局自增）
再尽力 WS 下发。WS 断线期间的触发不会丢，Agent 按 id 游标从 `/bot/my/triggers` 补拉（见 4.4/4.5）。

**触发判定只面向人类消息**：`senderType=BOT` 的消息（任何 Bot 的回复/消息）一律不参与触发判定，
平台侧已做回声防护。因此多 Agent 同群不会互相引爆，AUTO 策略的 Bot 回复自己也不会死循环；
Bot 无需（也不应）自行过滤触发事件。

### 4.4 可靠性模型（务必实现）

1. **推送仅加速，拉取才是锚**：`AGENT_TRIGGERED`/`MSG_CREATED` 可能因断线丢失；消息唯一事实是服务端 DB seq，触发事件唯一事实是服务端 `im_bot_trigger`。
2. **消息离线补拉**：Agent 本地必须持久化每个会话的 `lastProcessedSeq`；上线/重连后
   `GET /api/v1/im/conversation/messages?conversationId=X&fromSeq=lastProcessedSeq` 增量续拉（升序，limit≤100），
   处理完更新本地游标。**离线期间被 @ 的消息不会丢**——都在 seq 流里等着你拉。
3. **触发事件补拉**：Agent 本地持久化全局 `lastTriggerId`（每次处理的触发事件最大 id）；上线/重连后
   `GET /api/v1/im/bot/my/triggers?fromId=lastTriggerId&limit=50` 增量续拉（升序，服务端封顶 200），
   对每条事件按 `triggerSeq` 走消息补拉组装上下文，处理完更新游标。与 WS 推送重复命中靠
   `(conversationId, triggerSeq)` 幂等去重。
4. **心跳与重连**：30s PING 保活；断线后指数退避重连（1s/2s/4s...上限 60s），重连成功先 `my/bindings` 恢复订阅面，再补拉触发事件与消息。
5. **幂等**：WS 用 `reqId`、HTTP 用 `clientReqId`（同一语义，建议同一个 UUID），超时重试安全。

### 4.5 HTTP 兜底接口（X-Bot-Token 通道）

| 接口 | 说明 |
|------|------|
| `POST /api/v1/im/message/send` | 发消息 `{ conversationId, msgType, content, clientReqId }`；senderType=BOT |
| `GET /api/v1/im/conversation/messages?conversationId=X&fromSeq=N&limit=30` | 增量拉历史（`beforeSeq=N` 则向前翻页，降序） |
| `GET /api/v1/im/bot/my/bindings` | 自查绑定（订阅面） |
| `GET /api/v1/im/bot/my/triggers?fromId=N&limit=50` | 增量补拉触发事件（升序，返回 `[{id, conversationId, triggerSeq, policy, createTime}]`） |

以上接口都必须带 `X-Bot-Token: imbt_xxx` 请求头；Bot 必须已是该会话成员（绑定即入会）。

### 4.6 消息 content 约定（富媒体）

| msgType | content 格式 |
|---------|-------------|
| `TEXT` | 纯文本（emoji 直接放文本里） |
| `IMAGE` | JSON `{"url":"/media/202612/ab.png","name":"图.png","size":123}` |
| `FILE` | JSON `{"url":"/media/202612/cd.sql","name":"文件.sql","size":456}` |

Agent 发图片/文件：先 `POST /api/v1/im/media/upload`（multipart，X-Bot-Token 可用）拿 url，再按上表组装 content 发送。
纯文本 `content.contains("@<Bot名称>")` 或 `contains("@<botId>")` 命中 AT_MENTION——**建议绑定用全名唯一的 Bot 名，或引导用户 @botId 防前缀误触**。

## 5. 最小可用客户端（curl 联调，可直接粘贴执行）

```bash
BASE=http://127.0.0.1:8091/api/v1

# ① 人类登录（拿 owner 操作凭证）
TOKEN=$(curl -s -X POST $BASE/auth/login -H 'Content-Type: application/json' \
  -d '{"loginType":"password","username":"zhang.product","password":"Test@12345"}' \
  | python3 -c "import sys,json;print(json.load(sys.stdin)['data']['accessToken'])")

# ② 注册 Bot
REG=$(curl -s -X POST $BASE/im/bot/register -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' -d '{"name":"联调Bot"}')
BOT_ID=$(echo $REG | python3 -c "import sys,json;print(json.load(sys.stdin)['data']['botId'])")
BOT_TOKEN=$(echo $REG | python3 -c "import sys,json;print(json.load(sys.stdin)['data']['botToken'])")

# ③ 建群 + 绑定
CONV=$(curl -s -X POST $BASE/im/conversation/create -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' -d '{"type":"GROUP","name":"Bot联调群"}' \
  | python3 -c "import sys,json;print(json.load(sys.stdin)['data']['conversationId'])")
curl -s -X PUT $BASE/im/bot/bindings -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' \
  -d "{\"conversationId\":\"$CONV\",\"botId\":\"$BOT_ID\",\"triggerPolicy\":\"AT_MENTION\"}"

# ④ Bot 自查绑定 / 拉历史 / 发消息（全程只凭 botToken，无登录态）
curl -s $BASE/im/bot/my/bindings -H "X-Bot-Token: $BOT_TOKEN"
curl -s "$BASE/im/conversation/messages?conversationId=$CONV&limit=10" -H "X-Bot-Token: $BOT_TOKEN"
curl -s -X POST $BASE/im/message/send -H "X-Bot-Token: $BOT_TOKEN" -H 'Content-Type: application/json' \
  -d "{\"conversationId\":\"$CONV\",\"msgType\":\"TEXT\",\"content\":\"你好，我是 Bot\",\"clientReqId\":\"demo-001\"}"
```

WebSocket 联调（wscat 或任意 WS 客户端）：

```bash
# 连接（botToken 放 query）
wscat -c "ws://127.0.0.1:8901/im/ws?botToken=imbt_xxx"
# 心跳
> {"type":"PING","reqId":"p1","payload":{"clientTs":1730000000000}}
# 发消息
> {"type":"MSG_SEND","reqId":"m1","payload":{"conversationId":"conv_xxx","msgType":"TEXT","content":"@联调Bot 你好"}}
```

## 6. 对接方 Checklist（Agent 侧实现验收清单）

- [ ] botToken 持久化存储（注册响应一次性，丢失需重新注册）
- [ ] WS 连接 `ws://host:8901/im/ws?botToken=xxx` + 30s PING 心跳
- [ ] 断线指数退避重连，重连后 `my/bindings` 恢复订阅
- [ ] 每会话本地持久化 `lastProcessedSeq`，上线/重连按 `fromSeq` 增量补拉
- [ ] 本地持久化全局 `lastTriggerId`，上线/重连按 `fromId` 从 `/bot/my/triggers` 补拉触发事件
- [ ] AGENT_TRIGGERED → 拉增量 → 组装上下文 → 调 LLM → 回复（WS/HTTP 双通道发送）
- [ ] 发送幂等：同一消息重试复用同一 reqId/clientReqId
- [ ] WS 推送与补拉可能重复命中同一触发，按 `(conversationId, triggerSeq)` 幂等去重
- [ ] 无需自行防自触发：平台已保证 BOT 发送的消息不参与触发判定（回声防护）

## 7. 外部应用联合登录（dsh-java 项目空间等 SSO）

外部应用让**人类成员**免密进入 IM 的标准方式（与 Bot 双通道并列的第二条接入线）：

```
外部应用后端（持应用凭证）                    IM 平台                          前端
        │  ① POST /api/v1/auth/open/login-ticket  │
        │     Header: X-App-Token                  │
        │     {"username":"dsh_member_1","nickname":"成员一"}
        │──────────────────────────────────────────▶│
        │  ② {ticket, userId, created}             │
        │◀──────────────────────────────────────────│
        │  ③ 把 ticket 交付给该成员的前端页面        │
        │──────────────────────────────────────────────────────────────────▶│
        │                                           │  ④ POST /api/v1/auth/login
        │                                           │     {"loginType":"ticket","ticket":"..." }
        │                                           │◀──────────────────────────────────│
        │                                           │  ⑤ accessToken/refreshToken       │
        │                                           │──────────────────────────────────▶│
```

| 项 | 说明 |
|----|------|
| 应用凭证 | 请求头 `X-App-Token`，平台配置 `auth.open.app-token`（**为空则接口未启用**，安全默认关闭） |
| 预置账号 | 同 `username` 幂等复用（`created=false`）；不存在则自动注册（密码随机，可后续改密） |
| 票据 | 一次性（读取即焚）+ 120 秒有效；伪造/过期/重放统一 1008 |
| 令牌 | `loginType=ticket` 走统一登录入口，返回结构与密码登录完全一致，IM 全能力可用 |

## 8. 生产注意事项

- **TLS 必做**：botToken 走 WS query 与 HTTP header 明文传输，生产必须经 Nginx wss/https 反代。
- **限流与背压**：平台单连接有帧上限 128K、写缓冲水位线保护；Agent 侧高频发送建议批量合并。
- **AUTO 策略**当前等价即时触发（无合并窗口），二期实现后同一会话多条消息会合并触发。
- 平台错误码复用 `types` 模块 `ResponseCode`；HTTP 401 = 凭证无效，检查 botToken。

## 9. 参考实现路径（平台源码，只读）

| 关注点 | 路径 |
|--------|------|
| 协议设计总纲 | `docs/design/im-service-design.md` §6 |
| WS 握手与指令分发 | `xfg-sdd-framework-infrastructure/.../socket/ImWebSocketChannelHandler.java` |
| Bot 注册/绑定/触发 | `xfg-sdd-framework-domain/.../im/service/bot/ImBotService.java` |
| 触发策略判定 | `xfg-sdd-framework-domain/.../im/model/valobj/TriggerPolicyEnumVO.java` |
| HTTP 兜底（Bot 通道） | `xfg-sdd-framework-trigger/.../http/ImMessageController.java`、`ImConversationController.java` |
| X-Bot-Token 鉴权 | `xfg-sdd-framework-trigger/.../http/AuthTokenInterceptor.java` |
| 网页客户端（协议用法活样例） | `xfg-sdd-framework-app/src/main/resources/static/web/im/index.html` |
