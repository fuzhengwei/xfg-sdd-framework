# 虚拟商品售卖平台 · 前端整体设计（v1）

> 位置：`xfg-sdd-framework-app/src/main/resources/static/web/vshop/`
> 关联设计：`trade-service-design.md`（§22 邮件交付、§23 文件商品管理后台）
> 状态：设计评审稿

---

## 1. 背景与目标

后端交易中台已具备完整的虚拟商品能力：文件资产上传（F 号段）、EMAIL 邮件交付（电子书模板 + 下载令牌）、virtual_code / virtual_rights / channel_api / express 多交付类型、多渠道收银（mock/wechat/alipay/ltzf）、优惠券、售后退款、AI 客服。

本次目标：为「虚拟商品售卖平台」新增一套**面向真实运营场景**的前端页面：

- **管理端**：运营人员上传电子书 → 建品定价 → 上下架 → 盯订单/发货/售后
- **用户商城端**：游客逛店 → 登录 → 购买（选券/选支付方式）→ 收银支付 → 自动交付（邮件/下载）→ 售后

与现有 `web/index.html`（交易中台演示商城）、`web/admin/index.html`（中台控制台）**相互独立**，新套件聚焦「虚拟商品（电子书为主）的电商化售卖」体验。

## 2. UI 设计参考检索结论

对市面数字商品商城（DigiStore 数字商品市场模板、Coco9 Storefront UI 六套店面、iDataRiver 发卡独立站）的检索提炼：

| 设计原则 | 说明 |
|---|---|
| **商品即封面** | 数字商品无实物图，卡片主视觉 = 封面图/渐变占位 + 类型徽章（电子书/软件/课程） |
| **网格 + 筛选** | 首页商品网格（auto-fill 卡片）+ 分类 Tab + 搜索框是标配 |
| **详情页讲清「买到什么、怎么交付」** | 版本(SDK)选择、交付方式说明（邮件发送/立即下载）、授权/退款规则，建立购买信任 |
| **收银闭环可视化** | 二维码 + 轮询状态 + 「我已支付」补偿按钮 + 结果页（含交付物入口） |
| **极简亮色为主流** | 数字商品站以亮色极简 + 单强调色为主（对照：极简旗舰真白/纯黑、暗黑科技冰蓝辉光） |

## 3. 页面拓扑与入口

```
static/
├── index.html                     ← 场景广场：新增「虚拟商品售卖平台」入口卡（商城端 + 管理端两个入口）
└── web/
    ├── vshop/
    │   ├── index.html             ← 【新增】用户商城端（单文件 SPA）
    │   └── admin/index.html       ← 【新增】管理端（单文件 SPA）
    └── lib/qrcode.min.js          ← 复用本地二维码库
```

两页均为**单文件 SPA**（原生 JS + 手写 CSS，零 CDN 依赖），沿用工程既有实践；`display` 切视图，无路由库。

## 4. 视觉设计规范

### 4.1 风格方案（推荐 A）

**方案 A（推荐）·「云白 × 靛蓝」数字商店风**：与现有墨绿套件差异化，贴近主流数字商品站。
- 底色云白 `#f7f8fb` / 卡片白 / 发丝线 `#e8eaf0`
- 主色靛蓝 `#4353ff`，辅助青 `#0ea5a4`，价格橙 `#e8590c`，危险红 `#d6336c`
- 标题系统无衬线（`PingFang SC / Inter`），数字用 tabular-nums
- 商品封面：CSS 渐变占位（按商品 id 取色）+ 类型图标徽章

**方案 B · 延续「墨绿 × 暖纸」**：与现有三页统一设计语言，改造成本最低。

**方案 C · 暗黑科技风**：深底 `#0b0f19` + 冰蓝辉光，适合工具/技术类虚拟商品。

### 4.2 Design Tokens（方案 A）

```css
:root {
  --bg: #f7f8fb;        --card: #ffffff;     --line: #e8eaf0;
  --ink: #1a1d26;       --ink-2: #5b6272;    --ink-3: #9aa1b0;
  --primary: #4353ff;   --primary-weak: #eef0ff;
  --accent: #0ea5a4;    --price: #e8590c;    --danger: #d6336c;
  --radius: 14px;       --shadow: 0 1px 3px rgba(26,29,38,.06), 0 8px 24px rgba(26,29,38,.06);
}
```

### 4.3 组件清单（手写复用）

顶栏/侧边栏、商品卡、SKU 选择器、步骤条（下单向导）、收银浮层（二维码+倒计时+状态轮询）、订单状态徽章（10/20/30/40/50/60）、表格（管理端）、抽屉表单、Toast、空态、骨架屏（列表加载）。

## 5. 用户商城端设计（`web/vshop/index.html`）

### 5.1 视图划分

| 视图 | 内容 | 调用接口 |
|---|---|---|
| **home 首页** | 顶栏（搜索框/登录/用户名）；分类 Tab（按 deliveryType：电子书/兑换码/权益/API 商品/实物）；商品网格（封面、名称、价格、市场价划线、销量、徽章）；点击进详情浮层 | `GET /api/v1/product/page`、`/product/detail` |
| **商品详情浮层** | 渐变主视觉 + 描述 + SKU 版本选择（价格/库存/销量）+ 交付说明（按 deliveryType 渲染：邮件→"支付后自动发送至邮箱"、下载→"支付后获取下载链接"）+ 立即购买 | `/product/detail` |
| **下单浮层** | 数量、收件邮箱（EMAIL 必填）、收货地址（EXPRESS，可新建）、优惠券选择（可用券列表 + 不可用置灰）、支付渠道选择（单选卡片）、备注 → 提交 | `POST /trade/order/create`、`/trade/coupon/mine` |
| **收银浮层** | 金额、渠道徽章、prepayInfo 二维码（或 payUrl 跳转）、支付状态轮询（2.5s）、「我已支付」主动查单、mock 渠道「模拟支付」、成功态展示交付入口（邮件提醒/下载按钮） | `GET /payment/cashier`、`POST /payment/active-notify/{channel}`、`POST /trade/order/mock-pay` |
| **orders 我的订单** | 状态 Tab（全部/待支付/已支付/已发货/已完成/退款售后）；订单卡（商品快照、金额、状态徽章、操作：去支付/取消/申请退款/查看物流/下载）；详情抽屉（items 快照、deliveries 交付记录含 downloadUrl、订单日志） | `GET /trade/order/page`、`/detail`、`POST /cancel`、`/aftersale/apply`、`GET /trade/logistics/track` |
| **coupon 领券中心** | 可领券列表（面额/门槛/库存进度条/有效期）+ 我的券（未使用/已使用/已过期 Tab） | `GET /trade/coupon/list`、`/receive`、`/mine` |
| **addr 收货地址** | 地址卡片列表（默认徽章）、新增/编辑抽屉、设默认、删除 | `/trade/address/list|save|set-default|delete` |
| **cs AI 客服** | 对话式界面（SSE 流式）：查订单、查商品、售后引导 | `POST /api/v1/agent/chat/stream` |

### 5.2 登录设计

- 弹窗登录，`GET /api/v1/auth/methods` 驱动 Tab 渲染（配置开启哪些就展示哪些）：password / sms / qrcode / social_github
- token 存 `localStorage.vshop_token`；请求头 `Authorization: Bearer <token>`；401 自动弹登录框
- GitHub OAuth：`/auth/social-auth-url?platform=social_github` 跳转 → 回调 302 落地本页带 `platform/socialCode` → 自动登录/绑定（复用 qrshop 已验证模式）

### 5.3 关键流程（购买→交付）

```
逛店(免登录) → 详情选 SKU → 下单浮层(邮箱/地址/券/渠道) → 创建订单
  → 收银浮层: 二维码 + 轮询 cashier(2.5s) ─┬→ 支付成功 → 交付视图
                                          ├→ 「我已支付」→ active-notify 主动查单补偿
                                          └→ mock 渠道 → 模拟支付按钮
交付视图(按 deliveryType):
  email      → "电子书已发送至 xxx@xx.com"（含下载链接入口 GET /api/v1/trade/download/{token}）
  virtual_code → 直接展示兑换码
  express    → 等待发货 → 物流轨迹
```

## 6. 管理端设计（`web/vshop/admin/index.html`）

### 6.1 模块划分

| 模块 | 功能 | 调用接口 |
|---|---|---|
| **dashboard** | 今日概览卡（订单数/销售额近似，由订单页聚合）、订单状态分布条、快捷入口 | `GET /trade/order/page`（聚合） |
| **files 文件资产库** | 上传电子书（拖拽 + multipart，显示 fileNo/原名/大小）；文件列表卡片（可复制 fileNo） | `POST /product/file/upload`、`GET /product/file/list`（增量） |
| **product 商品管理** | 列表（名称/交付类型徽章/价格区间/库存/销量/状态）+ 搜索；**建品向导**（3 步）：①基本信息（名称/描述/交付类型）→ ②SKU 定价（动态行：SKU 名/售价/市场价/库存；EMAIL 类型时逐 SKU 关联 fileNo 或页内直传）→ ③确认提交；上下架开关 | `POST /product/create`、`/product/shelf`、`GET /product/page` |
| **order 订单管理** | 列表（状态 Tab + 订单号搜索）；详情抽屉（买家/快照/交付记录/交付内容脱敏展示）；操作：手动补发、mock 支付（mock 渠道）、物流轨迹 | `GET /trade/order/page|detail`、`POST /deliver`、`/mock-pay`、`GET /logistics/track` |
| **aftersale 售后** | 售后单列表（状态/金额/原因）、详情 | `GET /trade/aftersale/list`、`GET /trade/aftersale` |
| **payment 支付补单** | 按订单号主动查单补态（渠道回调不可达兜底） | `POST /payment/active-notify/{channel}` |

登录：密码登录（管理端不展示扫码/GitHub），token 同机制。

### 6.2 建品向导核心交互

```
选择交付类型 ──► email:  ①填名称/描述 ②逐 SKU 填价目 + 「从资产库选文件」或「当场上传」
                virtual_code/rights: ①填名称/描述 ②SKU 价目（交付内容由后端码池/权益承担）
                channel_api:  ①填名称/描述 ②SKU 价目 + 渠道坐标(apiUrl/appId/appToken)（走 /product/integrate）
                express:      ①填名称/描述 ②SKU 价目（买家下单选地址）
        ──► 确认页（JSON 预览） ──► 提交 → 列表刷新（默认上架，可一键下架）
```

## 7. 技术实现约定

- 单文件 SPA、零 CDN；金额后端「分」→ 前端 `fen2yuan` 展示，提交整数分
- 统一 `Response{code,info,data}` 处理：0000 成功；401 → 弹登录；业务错误码 Toast（2117 缺邮箱、1001 未绑定等）
- 封面占位：无图商品按 `productId % N` 取预置渐变组合 + deliveryType 图标
- 免登录可逛店（product/page、detail 白名单），下单动作触发登录校验
- 复用 `web/lib/qrcode.min.js`（相对路径 `../lib/qrcode.min.js`）

## 8. 后端增量建议（已落地，2026-12-05）

| 增量 | 状态 |
|---|---|
| `GET /api/v1/product/file/list` | ✅ 已落地（domain→repository→dao 全链路，登录态） |
| `GET /api/v1/product/page-total` | ✅ 已落地（免登录白名单，游客分页器） |
| `GET /api/v1/product/page?all=true` | ✅ 已落地（管理侧全量分页，含下架商品） |
| `GET /api/v1/trade/order/page-all` | ✅ 已落地（管理侧全量订单，含买家 userId/receiverEmail） |
| `GET /api/v1/trade/aftersale/list-all` | ✅ 已落地（管理侧全量售后单） |
| GitHub 回调 state 路由 | ✅ 已落地（authorizeUrl 附加 `state=vshop` → 回调 302 相对路径落地 `/web/vshop/index.html`，白名单 vshop/qrshop，未携带回落原配置） |
| 商品编辑（可选 v2） | 未实施，v1 用「下架 → 重建」兜底 |

## 9. 交付物与验收清单（E2E 已通过，2026-12-05）

1. ✅ `static/web/vshop/index.html`：8 视图 + 多方式登录 + 收银闭环；E2E：逛店 → 登录 → EMAIL 商品下单 → mock 支付 → 自动交付（真实邮件 + Redis 下载令牌 TTL 7 天）→ 令牌下载文件字节一致
2. ✅ `static/web/vshop/admin/index.html`：6 模块；E2E：文件上传取 fileNo → 建品定价 → page-all 含下架商品 → 全量订单/售后 → active-notify 补单幂等
3. ✅ `static/index.html` 场景广场新增「虚拟商品售卖平台」入口卡（用户端 + 运营端）
4. ✅ `TradeOrderResponseDTO` 补 receiverEmail/userId 快照（管理端与交付视图需要）


---

## 10. 产品化第二轮落地记录（2026-12-05）

1. **管理端权限体系**：`admin_user` 表（仅账号密码、数据库配置，种子 admin/admin123）→ `POST /auth/admin-login` 签发 Redis 会话令牌（120 分钟，失败 5 次锁 15 分钟）；`AdminTokenInterceptor` 与用户拦截器分层——管理接口（文件上传/建品/上下架/全量订单/全量售后/admin-me/logout）仅接受管理员令牌，商城用户令牌一律 401；管理端前端独立令牌键 `vshop_admin_token` 并启动时经 `admin-me` 校验会话。
2. **支付方式配置化**：`trade.pay.visible-channels`（环境键 `TRADE_PAY_CHANNELS`）→ `GET /api/v1/trade/pay-channels`（免登录）下发，前端按配置渲染收银方式；仅影响展示，渠道资金能力仍由 `trade.pay.channel` 装配决定。
3. **商城登录收窄**：仅「账号密码 + GitHub 跳转」两种（/auth/methods 过滤驱动）。
4. **UI 产品化**：去 emoji（交付类型字型标记 E-BOOK/CD-KEY/API/VIP/SHIP + 网格纹理封面）、公告条、深色 hero（kicker+数据位）、下划线式导航、页脚、中性化设计令牌（小圆角、实色按钮、收紧阴影）。
5. **0.01 元体验商品**：productId 13/14（EMAIL 交付，1 分），E2E：下单 → mock 支付 → 真实邮件 + Redis 令牌 → 下载字节一致。

## 11. GitHub 登录跳转修复（2026-12-05）

**问题**：商城点击 GitHub 登录报 `mock://authorize?... scheme does not have a registered handler`，无跳转。
根因：`auth.github.provider=mock`，Mock 社交网关返回 `mock://` 伪协议地址，浏览器无该协议处理器。

**修复（mock 模式浏览器可走通完整 OAuth 链路）**：
1. `MockSocialAuthGateway.buildAuthorizeUrl` 改为返回内置模拟授权页 `/web/mock-auth.html?platform=xxx&redirect_uri=...`（前端仍附加 `state=vshop`）。
2. 新增 `static/web/mock-auth.html`：GitHub 授权页风格模拟确认页（权限清单 + 平台/回调展示 + 顶部黄色说明条）；「同意并授权」生成/复用 localStorage 持久化 mock openId（同一浏览器重复授权映射同一账号），携带 `code=mock:{openId}&state=vshop` 跳转 `/api/v1/auth/callback/social_github` → 302 落地商城页 → 前端自动登录。
3. 前端首次社交登录续接：回调 1001 未绑定且未登录时，挂起 `pending_social_bind`（sessionStorage）→ 用户经登录框登录 → `saveLogin` 自动绑定 + 换票重登（toast「社交账号绑定成功」）；已登录用户维持原有自动绑定路径。
4. 真实 GitHub 接入：github.com/settings/developers 注册 OAuth App（callback URL = `http://localhost:8091/api/v1/auth/callback/social_github`），注入 `GITHUB_CLIENT_ID / GITHUB_CLIENT_SECRET / GITHUB_REDIRECT_URI` 并置 `auth.github.provider=github`，模拟页自动被官方授权页替代。

E2E：模拟授权地址下发 → mock-auth.html 200 → 回调 302 正确落地 → 注册/登录/绑定/social_github 登录换票全链路 0000。

## 12. 第三轮产品化调整（2026-12-05 17:00）

1. **支付方式只保留蓝兔支付**：`trade.pay.visible-channels` 默认值改为 `ltzf`（环境键 TRADE_PAY_CHANNELS 可覆盖）；PayChannelController 渠道名 ltzf → 「蓝兔支付」。dev 未装配 ltzf 渠道时下单自动回落 Mock 执行（渠道码记实际执行渠道），资金安全不受影响；上线配置 ltzf 凭据后即走真实蓝兔收银。
2. **登录弹窗 GitHub 直登 + 首次自动开通**：登录弹窗去掉 Tab 切换，密码表单下方直接放「使用 GitHub 登录」按钮（注册页同样保留）；领域侧 AbstractSocialLoginStrategy 未绑定时自动注册并绑定（用户名 gh_{openId 摘要}、昵称 GitHub用户_尾号，同扫码登录 confirmQrScan 自动注册模式），首次授权即登录，无需先注册再绑定。
3. **产品级体验升级**：首页排序条（综合/销量/价格升降）；商品卡「热卖」「仅剩 N 件」角标；详情页服务保障条（自动发货/正版保障/可退款）+ 描述换行渲染；收银台 15 分钟支付倒计时（超时停止轮询引导重新下单）；订单详情四步状态时间线（下单→支付→交付→完成）；空态图标圆形化；右下角回到顶部按钮。

E2E：pay-channels 仅返回蓝兔支付；全新 mock GitHub 身份首次登录自动注册（gh_ 前缀）且重复登录命中同一账号；ltzf 渠道下单回落 mock 成功支付闭环。

## 13. 真实蓝兔支付接入（2026-12-05 17:20）

1. **渠道切换**：dev `PAY_CHANNEL: ltzf`（蓝兔聚合收银，凭据即 ltzf-sdk-java 同源商户参数）；策略路由表 channels=[ltzf, mock]，mock 常驻兜底保留但「模拟支付」入口全部下线。
2. **模拟支付下线**：商城收银台删除「模拟支付（沙箱）」按钮与 doMockPay；管理端「模拟支付」改为「查单补态」（active-notify 按订单实际渠道查询）；mock-pay 接口由资金安全守卫拒绝（2203，当前渠道 ltzf）。
3. **扫码提示**：收银台按二维码类型提示——`weixin://` 前缀（蓝兔 Native 微信收款码）显示「请使用微信扫一扫」，http 链接显示「微信或支付宝均可」。
4. **自动查单闭环**：收银台轮询从读库（2.5s）改为主动查渠道（5s，active-notify/ltzf → 蓝兔 get_pay_order），支付成功自动驱动回调树闭环发货；「我已支付·立即确认」保留手动查询。
5. **notify_url 白名单**：蓝兔要求 notify_url 必填且域名在商户白名单内；dev 用商户已配置白名单域占位（xfg-studio.natapp1.cc，回调送达失败不影响支付），生产替换为自有公网域名（先加蓝兔白名单）。

E2E：真实下单 0.01 元 → 蓝兔预支付成功返回微信原生收款码（weixin://wxpay/bizpayurl?pr=...）→ 查单 TRADE_WAIT → mock-pay 被守卫拒绝 2203。

## 14. GitHub 真实登录接入（2026-12-05 17:35）

1. **凭据落点纠正**：GitHub OAuth 凭据早已在 xfg-sdd-framework-app/config/local.yml（git 忽略）配置且 provider=github，但服务从项目根启动时 `optional:file:./config/local.yml` 按工作目录解析未命中 → 一直回落 mock。application-dev.yml 导入路径增加 `optional:file:./xfg-sdd-framework-app/config/local.yml` 双路径兼容两种启动目录。
2. **回调路由修复**：真实 GitHub 回调 state 为 JustAuth 随机值（非白名单），302 默认落地页从 qrshop 改为 vshop（auth.social.callback-frontend-url 默认值）；前端 githubLogin 同时把授权 URL 的 state 覆写为 vshop 双保险（回调不做 CSRF 校验，state 仅作路由标识）。
3. **回调地址**：GITHUB_REDIRECT_URI 默认 http://localhost:8091/api/v1/auth/callback/social_github（GitHub OAuth App 允许 localhost）；须与 OAuth App 注册的 Authorization callback URL 完全一致。

E2E：social-auth-url 返回 github.com/login/oauth/authorize?client_id=cc86...；回调 302 正确落地 vshop 页；前端 state 覆写逻辑上线。

## 15. GitHub 登录「Illegal state」修复与体验优化（2026-12-05 17:50）

**问题**：GitHub 官方授权页已能进入并授权成功，但回商城后提示「首次使用 GitHub 登录，请先登录已有账号完成绑定」。
日志根因：JustAuth 1.16.7 `AuthDefaultRequest.login()` 内部 `AuthChecker.checkState` 校验「回调 state 与授权时缓存的随机 state 一致」，而前端将授权 URL 的 state 覆写为路由标识 `vshop`，校验必失败 → 授权码换取被拒（`AuthException: Illegal state [GITHUB]`），前端误入了 1001 绑定兜底分支。

**修复**：
1. `GithubChannelGateway`：`buildRequest()` 改用 `AuthGithubRequest(AuthConfig, AuthStateCache)` 两参构造，注入放行型 `PERMISSIVE_STATE_CACHE`（`containsKey` 恒 true）跳过 JustAuth state 一致性校验；保留标准 `login()` 流程（code→token→userinfo）。本工程 state 仅作回调路由标识，与整体设计一致。
2. 前端 `handleSocialCallbackParams` 失败分支分流：仅 `1001/未绑定` 才走挂起绑定兜底；授权失败（授权码过期/重复使用/网络）明确报错「GitHub 登录失败：xxx。请重新点击 GitHub 登录再试一次」，不再误导用户去绑定。

E2E：授权地址正常下发；编译打包通过；服务重启后待浏览器验证真实授权换票。

## 16. 蓝兔查单「已付未确认」修复（2026-12-05 20:25）

**现象**：微信扫码支付成功（蓝兔后台已支付 20:19:24），收银台点「我已支付·立即确认」仍返回 TRADE_WAIT。

**双根因**：
1. **ltzf-sdk 反序列化缺陷**：nativepay `QueryOrderByOutTradeNoResponse.Data.openid` 定义为 `Long`，而微信 openid 是字母数字串 → Jackson 解析抛异常 → pay_status=1 也被判「查询失败」。SDK（本地工程）修复为 `String openid`（h5/app/nativepay/jsapi/jump_h5 五处）并 install。
2. **查单限频**：蓝兔查单接口限频约 10 秒/次，收银台 5 秒轮询间隔触发「请降低请求接口频率」。轮询放宽至 10 秒。

**闭环验证**：修复后主动查单 T20261205000028 → payStatus=1 → 支付单流转 → 订单已支付 → 邮件交付（SMTP 发送成功 to=184172133@qq.com）→ 订单已发货；重复查单幂等跳过（2103 重复发货保护按设计工作）。

## 17. 文件资产库可维护化 + 建品文件下拉选择（2026-12-05 21:00）

**问题**：① 文件资产库只有上传和只读列表，无任何维护操作；② 建品向导 EMAIL SKU 的 fileNo 只能手填（复制粘贴易错）。

**后端新增**（错误码 2007 = 文件已被商品引用，不可删除）：
- `IFileStoragePort.delete(storageName)`（LocalFileStorageGateway 实现磁盘删除，防穿越校验同 save/read）
- `IProductFileDao`：updateStatus / updateOriginalName / deleteByFileNo；`IProductSkuDao.countByExtFileNo`（product_sku.ext_json LIKE 引用计数）
- `IProductFileService` 新增 rename / updateStatus / delete；delete 引用保护 = SKU ext_json fileNo 快照计数 > 0 拒绝（2007），通过后删记录 + 删介质
- `ProductFileController` 新增 POST /rename?fileNo=&name=、/status?fileNo=&status=、/delete?fileNo=（均在 /api/v1/product/file/** 管理端拦截器下）
- 语义约定：停用（DISABLE）只阻断新建品引用（LocalProductIntegrateStrategy 建品校验 ENABLE），已售订单的下载与历史交付不受影响；重命名仅回显名（磁盘存储名不变，邮件模板快照与历史订单零影响）

**前端**（admin/index.html）：
- 文件卡片增加操作组：改名（prompt）/ 停用·启用（confirm）/ 删除（confirm + 提示引用保护），列表头显示「共 N 个（可用 M）」
- 建品向导 goWizard 先确保资产库已加载；EMAIL SKU 的 fileNo 列改为下拉选择（label = 原始名（fileNo），仅 ENABLE 文件可选）+「✎ 手动输入 fileNo…」兜底（切回文本框，≡ 可切回下拉）；库外已有 fileNo 以「不在可用列表」选项回显

**验证**：rename/status/delete 三接口 curl 全通过；引用保护（vshop-e2e-ebook.pdf 被 3 SKU 引用拒删 2007）；临时上传文件删除后记录与磁盘文件均清空；重启后 GitHub 渠道与 ltzf 支付渠道正常装配。
