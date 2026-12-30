# xfg-sdd-framework

基于 DDD 六边形架构的企业级脚手架工程，内置 **IM 即时通讯平台（支持 AI Agent/Bot 对接）**、**商城交易域**与 **AI 协作开发技能包**。分层清晰、依赖方向受控，可直接作为中后台/IM/交易类业务的工程底座。

## 架构总览

```
xfg-sdd-framework/
├── xfg-sdd-framework-api/             # API 契约层：对外接口定义、DTO、统一 Response
├── xfg-sdd-framework-types/           # 公共类型层：Constants、ResponseCode、AppException
├── xfg-sdd-framework-domain/          # 领域层：核心业务（唯一依赖 types，纯净无框架侵入）
├── xfg-sdd-framework-case/            # 编排层：跨领域用例编排（依赖 domain）
├── xfg-sdd-framework-trigger/         # 触发层：HTTP / MQ / Job / WS 入站适配
├── xfg-sdd-framework-infrastructure/  # 基础设施层：仓储实现、DAO/PO、Redis、Gateway
└── xfg-sdd-framework-app/             # 启动模块：Application、config、mybatis mapper、yml
```

**依赖方向（严格受控，不可违反）：**

```
app ──→ trigger ──→ case ──→ domain ──→ types
  └──→ infrastructure ──→ domain（依赖倒置：domain 定义接口，infrastructure 实现）
```

## 核心特性

- **IM 即时通讯平台**：会话/好友/消息/媒体全量域模型，人类用户走 `JWT + HTTP 8091`，Bot 走 `botToken + WebSocket 8901` 双通道；触发判定（@提及 / AUTO / MANUAL）归平台，LLM 推理归 Agent 侧，平台不感知模型
- **AI Agent / Bot 开放对接**：任何技术栈的外部 Agent 可按协议 v1 六步接入（注册 → 绑定 → 自查订阅面 → WS 长连 → 事件循环 → 回复），配套《IM 平台 Agent 对接指南》，AI 读完即可独立开发
- **AI 协作开发技能包**：`AGENTS.md` 最高规范 + `xfg-ddd-skills`（17 篇专题文档），约束 AI 编码助手的分层设计、命名与设计模式落地（EnumVO 策略路由 / 责任链 / 规则树 / 策略路由树）
- **配置与执行分离**：外部资源凭证（LLM apiKey 等）存库走领域数据流（Repository → 配置实体 → Port），Port 实现零查库，杜绝凭证硬编码
- **商城交易域**：商品、支付渠道、交易、物流、售后、优惠券完整链路，支持微信扫码/Native 回调与 MQ 异步兜底发货
- **认证体系**：GitHub OAuth 登录、邮件验证码、Admin/用户双通道令牌拦截

## 技术栈

| 类别 | 选型 |
|------|------|
| 语言/运行时 | JDK 17 |
| 框架 | Spring Boot 4.0.2、MyBatis 4.1.0 |
| 存储 | MySQL 8、Redis |
| 消息 | RabbitMQ（可选，默认关闭，同步兜底 + 定时补偿） |
| 通信 | HTTP（8091）、WebSocket（8901）、SSE 流式 |

## 快速开始

### 环境准备

- JDK 17、Maven 3.8+
- MySQL（`127.0.0.1:3306`，库 `xfg_sdd_framework`，初始化脚本见 `docs/dev-ops/mysql/`）
- Redis（`127.0.0.1:6379`）

或一键拉起依赖环境：

```bash
docker-compose -f docs/dev-ops/docker-compose-environment.yml up -d
```

### 构建与启动

```bash
# 构建（JDK 17）
export JAVA_HOME=<你的 JDK17 路径>
mvn clean package -DskipTests

# 启动
cd xfg-sdd-framework-app
java -jar target/xfg-sdd-framework-app.jar --spring.profiles.active=dev
# 验证：日志出现 "Started Application" 且 Tomcat 监听 8091
```

敏感凭据（邮件、OAuth Client 等）通过 `local.yml` 注入：复制 `config/local.yml.example` 填写即可，不提交 git。

## 文档索引

| 文档 | 说明 |
|------|------|
| [AGENTS.md](AGENTS.md) | AI 协作开发最高规范：分层规范、设计模式标准、新功能开发流程 |
| `docs/dev-ops/skills/xfg-ddd-skills/` | DDD 开发技能包（SKILL.md 入口 + 17 篇 references 专题） |
| `docs/dev-ops/skills/im-agent-skills/SKILL.md` | IM 平台 Agent/Bot 对接指南（协议 v1，六步接入） |
| `docs/design/` | 核心设计文档：IM 服务、认证登录、Agent 业务工具、前端设计 |
| `docs/dev-ops/` | 部署配置：docker-compose、MySQL 初始化、natapp 内网穿透 |

## 分支说明

| 分支 | 说明 |
|------|------|
| `main` | 最新开发主线（IM 平台 + Agent 对接 + 商城交易） |
| `xfg-v1.0` | v1.0 基础脚手架版本 |
| `xfg-v2.0-im` | v2.0 IM 平台里程碑（已合入 main） |

## 相关参考

- [DDD 概念理论](https://bugstack.cn/md/road-map/ddd-guide-01.html) / [DDD 建模方法](https://bugstack.cn/md/road-map/ddd-guide-02.html) / [DDD 工程模型](https://bugstack.cn/md/road-map/ddd-guide-03.html) / [DDD 架构设计](https://bugstack.cn/md/road-map/ddd.html) / [DDD 建模案例](https://bugstack.cn/md/road-map/ddd-model.html)
- [Docker 使用文档](https://bugstack.cn/md/road-map/docker.html)

## License

[Apache License 2.0](LICENSE)
