# Agent 业务工具扩展分析（智能客服 / 数据运营助手）

> 状态：分析稿（待评审定版）
> 日期：2026-11-28
> 关联：trade-service-design.md、auth-login-design.md

## 1. 现状盘点

### 1.1 工具框架（已就绪，无需改动）

`domain/agent/service/tool/` 的工具 ACI 设计已经完备：

- **SPI**：`AbstractAgentTool`（name / description / inputSchema / execute）
- **注册中心**：`AgentToolbox` 构造器注入 `Map<String, AbstractAgentTool>` 自动收集，新增工具 = 新增一个工具类，零注册清单改动
- **Schema 对象化**：`ToolInputSchema` 链式构建 + 内置序列化
- **公共解析**：`ToolSupport`（参数解析 / 路径解析 / 截断）
- **两条铁则已落地**："执行权在宿主"、"异常也是观察"（工具异常转观察文本，Loop 不中断）

### 1.2 现有工具清单（全部是编码/宿主机环境类）

| 工具 | 类别 | 说明 |
|---|---|---|
| fs_read / fs_write / fs_edit / fs_glob / fs_grep | 文件操作 | 面向开发者编码场景 |
| run_command | 命令执行 | 高危，编码场景专用 |
| calculator / get_time / get_weather / web_fetch | 通用 | 场景无关，可全场景保留 |

**结论：这些工具没有业务语义、没有数据归属（userId）、没有权限边界，直接拿来做智能客服/数据运营助手是不够的。**

## 2. 三个核心差距（本次扩展要解决的本质问题）

### 差距一：工具执行上下文缺失（最关键，阻塞所有业务工具）

业务查询的第一要务是**数据归属**——"查我的订单"必须强制以当前登录用户身份过滤。但现状链路是：

```
ChatRequestEntity(userId ✅) → case 编排 → ModelInvokeEntity(❌ 无 userId)
    → AgentLoopService.run() → AgentToolbox.execute(toolName, arguments) → tool.execute(arguments)
```

`execute(String arguments)` 只携带模型给的入参，**工具拿不到 userId**。若靠提示词让模型自己传 userId，等于把数据权限交给模型——不可接受。

**方案：显式 ToolContext（推荐）**
- 新增 `ToolContext`（userId、场景 scenario、后续可扩展角色 role）
- `AbstractAgentTool.execute(String arguments, ToolContext context)` 重载；无身份需求的旧工具忽略 context
- `AgentLoopService.run()` 持有 context 并透传给 `AgentToolbox.execute(toolName, arguments, context)`
- userId 源头：`ChatRequestEntity.userId` 经 case 层带入 `ModelInvokeEntity`（新增字段）

显式传参而非 ThreadLocal，对齐项目"执行权在宿主"的哲学：宿主（工具箱）掌控执行权，也掌控身份。

### 差距二：工具与领域能力的接线方式

按分层铁律（domain 做内聚逻辑、case 做编排），工具是 agent 域的组成部分，**不应跨域直调他域 repository**。好消息是盘点后发现**领域服务接口已透出绝大多数查询方法**，工具只需要薄薄一层"调用 + 格式化为观察文本"：

| 业务查询 | 领域服务现有方法 | 缺口 |
|---|---|---|
| 订单详情（带归属校验） | `IOrderService.queryByOrderNoAndUser(orderNo, userId)` | 无 |
| 我的订单分页 | `IOrderService.queryPageByUser(userId, page, size)` | 无状态过滤参数，可接受 |
| 支付状态 | `IPaymentService.queryByMerchantOrderId(...)` | 无；orderNo→payMerchantOrderId 可从 OrderAggregate 取（`queryByOrderNoAndUser` 已回传） |
| 我的优惠券 | `ICouponService.queryMine(userId, status, limit)` | 无 |
| 可领券列表 | `ICouponService.queryAvailable(limit)` | 无 |
| 商品/SKU/库存 | `IProductService.queryProduct / queryOnShelfPage / loadSaleableSku` | 无 |
| 我的售后单 | `IAftersaleService.queryByUserId(userId, limit)` | 无 |
| 售后单号查询 | `IAftersaleService.queryByAfterSaleNo(afterSaleNo)` | 缺归属校验（工具层比对 userId 兜底） |
| 发货记录 | 仅 `IOrderRepository.queryDeliveryRecords(orderId)` | **服务层未透出**，需在 `IOrderService` 补只读方法 |
| 按订单号查售后 | 仅 `IAftersaleRepository.queryApplyingByOrderNo(orderNo)` | 工具层先查订单归属再查售后即可 |
| 聚合统计（GMV/状态分布/核销率/销量榜） | 无 | **二期新增** repository 聚合查询（SQL 端聚合，时间比较用 NOW()/DATE_SUB，遵守 DB 时间约定） |

**接线原则**：
- 只读工具 → 调领域服务接口（补齐少量缺口方法）
- 写操作工具（取消订单、申请售后、领券）→ **不做成工具直调领域服务**，三期经 case 编排收口（对齐"case 做跨域编排"铁律），且需用户二次确认机制

### 差距三：场景化工具路由缺失（安全 + 效果问题）

`AgentToolbox.listTools()` 目前把**全部工具**开放给**所有会话**。这意味着：
- 智能客服场景会暴露 `run_command`、`fs_edit` 等高危编码工具——既危险又干扰模型路由
- 数据运营助手和智能客服需要的工具集、system prompt、数据权限完全不同

**方案：引入"场景（Scenario）"概念**

```
场景 = system prompt + 工具子集 + 数据权限边界
```

- `ChatRequestEntity` 增加 `scenario` 字段（缺省默认场景）
- 场景注册可用配置/枚举起步：`coding`（现有全部工具）、`customer_service`（业务只读工具 + get_time/calculator）、`data_ops`（统计工具 + get_time）
- `AgentLoopService` 组装 `tools` 时按场景过滤 `AgentToolbox.listTools()`
- 场景与身份的关系：客服场景强制 userId 归属过滤；运营场景需要角色校验（auth 域角色，后续接入；一期可先以配置白名单收紧）

## 3. 目标工具矩阵

### 3.1 智能客服（customer_service 场景，全只读，userId 强隔离）

| 工具名 | 能力 | 数据来源 |
|---|---|---|
| `query_order` | 按订单号查详情（归属校验）；或查我的订单列表（分页+状态） | IOrderService |
| `query_delivery` | 查订单发货记录（快递单号/虚拟码/权益/渠道 API 交付物） | IOrderService（补透出） |
| `query_payment` | 查订单支付状态/渠道/支付时间 | IOrderService + IPaymentService |
| `query_aftersale` | 查我的售后单/按售后单号查进度（申请中/已退款/失败原因） | IAftersaleService |
| `query_my_coupons` | 查我的优惠券（未使用/已使用/已过期） | ICouponService |
| `query_available_coupons` | 查当前可领券活动（面额/门槛/有效期/余量） | ICouponService |
| `query_product` | 查商品详情/SKU 价格/库存/销量/交付方式 | IProductService |
| `get_time`、`calculator` | 保留（算优惠、答时间） | 通用 |

典型问答覆盖：我的订单到哪一步了、为什么退款失败、券为什么用不了、XX 商品多少钱还有货吗、我的支付成功了吗。

### 3.2 数据运营助手（data_ops 场景，全库聚合视角，二期）

| 工具名 | 能力 | 需新增 |
|---|---|---|
| `order_stats` | 时间段内单量/GMV、状态分布、待支付超时单量 | IOrderRepository 聚合查询（SQL 端聚合 + NOW()） |
| `coupon_stats` | 各券发放量/领取量/核销率 | ICouponRepository 聚合查询 |
| `product_sales_rank` | SKU 销量 TopN、滞销库存 | IProductRepository（sku 表已有 sales 字段，排序即可） |
| `pay_task_monitor` | pay_notify_task FAILED/WAITING 积压监控 | IPayNotifyTaskRepository 状态计数 |

**权限**：运营工具是全库视角，绝不能混入客服场景；一期先靠场景隔离 + 配置白名单，二期接 auth 角色校验。

## 4. 关键约束与风险

1. **数据权限是底线**：所有客服工具必须以 `ToolContext.userId` 过滤，复用 `queryByOrderNoAndUser` 等归属校验方法；售后单号查询等无归属参数的接口，工具层比对 userId 兜底。
2. **金额口径**：领域内金额单位为"分"（Integer），工具输出观察文本时应转为"元"并带单位，避免模型误读。
3. **观察文本裁剪**：分页 limit 设上限（如 ≤10），长列表用 `ToolSupport.clip` 截断，防止撑爆上下文。
4. **提示注入**：订单 remark 等用户可控字段会进入观察文本，属已知低风险；不在工具层做过滤，靠护栏链（SensitiveWordGuardFilter 已有）+ 模型侧约束。
5. **DB 时间约定**：二期所有统计 SQL 的时间计算统一 NOW()/DATE_SUB/DATE_ADD，禁止 Java Date 传参。
6. **写操作不进工具直调**：三期如做"帮我取消订单/申请退款"类动作型工具，必须经 case 编排 + 二次确认，工具只做参数收集与结果转述。

## 5. 实施路径（建议三期）

**一期：智能客服 MVP（本次开发范围建议）**
1. `ToolContext` 打通：ChatRequestEntity → ModelInvokeEntity → AgentLoopService → AgentToolbox → 工具
2. `IOrderService` 补 `queryDeliveryRecords(orderNo, userId)` 只读方法
3. 新增 6~8 个只读客服工具（§3.1），包结构对齐现有 `tool/impl/`
4. 场景过滤机制（coding / customer_service 两场景起步），编码工具收进 coding 场景

**二期：数据运营助手**
5. 各 repository 补聚合统计查询（SQL 端聚合）
6. 新增 4 个统计工具（§3.2）+ data_ops 场景
7. auth 角色接入，运营场景做角色校验

**三期：动作闭环（可选）**
8. 写操作工具经 case 编排（取消订单、申请售后、领券）+ 二次确认机制
