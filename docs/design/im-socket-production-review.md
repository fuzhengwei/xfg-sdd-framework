# IM Socket 生产可用性深度评审

> 评审范围：`infrastructure/socket`（NettyImServer / ImWebSocketChannelHandler / ImChannelManager / ImPushPortAdapter / ImSocketConfig / support）+ domain `ImSocketService` 推拉结合链路。
> 结论先行：**当前实现为"单实例生产可用"**——本次评审修复 6 项生产隐患后，单节点可承载约 5k~1w 并发长连接（4C8G 估算）；横向扩展需按 §4 清单补齐。

## 1. 链路梳理

```
客户端 ──ws /im/ws?ticket|botToken──▶ NettyImServer(8901)
  pipeline: HttpCodec → Aggregator(64KB) → IdleStateHandler(90s 读空闲)
            → WebSocketServerProtocolHandler → ImWebSocketChannelHandler(@Sharable)
握手: 一次性 ws-ticket（Redis 用后即焚）/ Bot Token SHA-256 比对 → ImChannelManager 登记
上行: EventLoop 内仅解码 → imBizExecutor(16 线程, 队列 10000) → ImSocketService 分发
下行: ImPushPortAdapter 遍历成员 Channel → writeAndFlush
离线补偿: MSG_SYNC 按 seq 游标补拉（推送是尽力而为，落库+游标是可靠性锚点）
```

**架构判断正确**：可靠性锚点放在「DB 顺序 seq + 客户端游标补拉」而不是「推送必达」，推送只做加速——这是 IM 业界标准模型（推拉结合），天然容忍推送丢失，不会丢消息。

## 2. 本次修复（已落地）

| # | 缺陷 | 等级 | 修复 |
|---|------|------|------|
| 1 | 业务池满时 `CallerRunsPolicy` 把阻塞 IO 拖回 EventLoop，冻结同 EventLoop 全部连接 | **严重** | 改 `AbortPolicy`，handler 捕获 `RejectedExecutionException` 回 `IM_SERVER_BUSY(2413)` 让客户端退避重试 |
| 2 | 推送无背压：慢消费者 TCP 堆积 → `ChannelOutboundBuffer` 无界增长 → OOM | **严重** | `WRITE_BUFFER_WATER_MARK 512KB/1MB` + 推送前 `channel.isWritable()` 检查，不可写跳过（seq 补拉兜底） |
| 3 | PING 也进业务池，池满时心跳回包延迟 → 客户端假掉线雪崩 | 中 | PING 在 EventLoop 直回 PONG（无阻塞 IO） |
| 4 | 单成员可无限开连接（重连风暴/恶意占用耗尽 fd+内存） | 中 | 单 routeKey 连接上限 8，超限回 `IM_CONNECTION_LIMIT(2414)` 并断开 |
| 5 | 上行单帧 1MB 过大（业务队列 10000 × 1MB = 10GB 潜在内存放大） | 中 | 帧上限收紧至 128KB（领域层 content 限 8000 字符，媒体消息只是 URL JSON） |
| 6 | `unregister` 的 empty 判断与并发 `register` 竞态可能误删整组连接 | 低 | `byMember.remove(key, value)` 双条件删除 |

## 3. 保留的正确设计（确认无需改动）

- **握手鉴权同步执行**（EventLoop 内 Redis/DB 各一次）：一次性开销、票据短 TTL，重连风暴下单次查询 <5ms，可接受；Bot token 查询走 DB 索引（token_hash 唯一键）。
- **seq 条带锁**：64 把锁按 conversationId hash 分散热点 + DB uk 兜底，正确。
- **clientReqId 幂等**：重发去重，正确。
- **@Sharable handler 单实例**：无状态成员（上下文都在 ChannelManager），正确。
- **30s 客户端心跳 / 90s 服务端读空闲**：3 倍余量，正确。
- **fastjson 2.0.28**：fastjson2 兼容包，无 1.x 历史漏洞。
- **启动失败不阻断应用**（降级 HTTP）：合理的故障隔离。

## 4. 遗留风险与生产前清单

### 4.1 上生产前必须做

| 项 | 说明 | 方案 |
|----|------|------|
| **TLS** | 8901 是明文 ws，凭据可被链路嗅探 | 由 Nginx/ALB 终结 TLS 反代 `wss://`（Netty 侧无需 SslContext，推荐）；或 pipeline 加 `SslHandler` |
| **单实例边界明确** | 连接路由在 JVM 内存（`ImChannelManager`），多实例间互不可见 | 两种路线：① DNS/ LB ip_hash 会话粘滞（简单，实例宕机靠重连+补拉恢复）；② Redis Pub/Sub 事件总线广播 `MSG_CREATED`，各实例只投递本地在线成员（标准做法，约 200 行改造） |
| **观察指标** | 线程池队列深度、在线连接数、写缓冲满跳过次数目前只有日志 | 暴露 Micrometer gauge：`byChannel.size()`、`imBizExecutor` active/queue、推送 skip 计数；告警阈值 queue > 5000 |

### 4.2 建议做（性能余量）

| 项 | 说明 | 收益 |
|----|------|------|
| 会话成员缓存 | `broadcastMessage` 每条消息查一次 `im_conversation_member`，大群高频时 DB QPS 高 | Caffeine 5s TTL，QPS 降 10x+ |
| Bot token 查询缓存 | Bot 重连风暴时 DB 查询放大 | Caffeine 30s（token 变更需主动失效） |
| Epoll | Linux 生产用 `EpollEventLoopGroup` 替代 NIO | 吞吐 +20%~30% |
| 群聊写扩散上限 | broadcast 是读扩散（成员各拉各的），成员 >500 的群推送循环变长 | 大群合并推送或异步化 |

### 4.3 容量估算（4C8G 单实例，修复后）

- 连接：EventLoop 默认 = 2×CPU ≈ 8 线程，空闲连接内存 ≈ 30KB/条 → **1 万连接 ≈ 300MB**，可承载
- 消息：业务池 16 线程，单条落库+推送 ≈ 5ms → 理论 3200 msg/s，DB 写是瓶颈（seq 锁 + insert），**实际 ≈ 800~1200 msg/s**
- 队列 10000 是 8~12s 的突发缓冲，持续超载靠 SERVER_BUSY 背压传导给客户端

## 5. 评审涉及文件

- `infrastructure/socket/NettyImServer.java`（水位线/帧上限）
- `infrastructure/socket/ImWebSocketChannelHandler.java`（PING 直回/拒绝处理/连接超限）
- `infrastructure/socket/ImChannelManager.java`（连接上限/竞态修复）
- `infrastructure/adapter/port/ImPushPortAdapter.java`（写背压）
- `infrastructure/socket/config/ImSocketConfig.java`（AbortPolicy）
- `types/.../ResponseCode.java`（2413/2414）
