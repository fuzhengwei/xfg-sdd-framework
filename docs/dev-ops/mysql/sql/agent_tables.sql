-- ============================================================
-- xfg-sdd-framework Agent 能力表结构
-- 设计要点：
--   1. agent_model_config   —— 用户自定义模型配置（配置与执行分离的"配置"侧）
--   2. agent_session        —— 会话（记录会话绑定的模型配置）
--   3. agent_session_message—— 会话消息（只存最终问答；Loop 中间工具载荷不落库）
-- 数据流：domain 经 IAgentModelConfigRepository（infrastructure 实现）查库取得配置，
--         随 ModelInvokeEntity 传入无状态 IAiModelPort 调用 LLM。
-- ============================================================

-- 模型配置表
CREATE TABLE IF NOT EXISTS agent_model_config (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    config_name   VARCHAR(64)  NOT NULL COMMENT '配置名称',
    user_id       VARCHAR(64)  NOT NULL COMMENT '所属用户，支持每人自定义',
    protocol_type VARCHAR(16)  NOT NULL DEFAULT 'openai' COMMENT '协议类型：openai/anthropic/ollama',
    base_url      VARCHAR(256) NOT NULL COMMENT 'api baseUrl（OpenAI 兼容端点）',
    api_key       VARCHAR(256) NOT NULL COMMENT '密钥（生产环境建议加密存储）',
    model_name    VARCHAR(64)  NOT NULL COMMENT '模型名，如 glm-4.7、deepseek-chat',
    temperature   DECIMAL(3,2) DEFAULT 0.70 COMMENT '默认温度',
    max_tokens    INT          DEFAULT 4096 COMMENT '单次最大 token',
    status        VARCHAR(8)   NOT NULL DEFAULT 'enable' COMMENT 'enable/disable',
    create_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    KEY idx_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT 'Agent 模型配置';

-- 会话表
CREATE TABLE IF NOT EXISTS agent_session (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    session_id      VARCHAR(64)  NOT NULL UNIQUE COMMENT '会话ID',
    user_id         VARCHAR(64)  NOT NULL COMMENT '用户ID',
    title           VARCHAR(128) COMMENT '会话标题（首条消息截取）',
    model_config_id BIGINT       NOT NULL COMMENT '本会话绑定的模型配置',
    status          VARCHAR(8)   NOT NULL DEFAULT 'active' COMMENT 'active/closed',
    create_time     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT 'Agent 会话';

-- 会话消息表
CREATE TABLE IF NOT EXISTS agent_session_message (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    session_id  VARCHAR(64) NOT NULL COMMENT '会话ID',
    seq         INT         NOT NULL COMMENT '会话内顺序号',
    role        VARCHAR(16) NOT NULL COMMENT 'user/assistant',
    content     TEXT        COMMENT '消息内容',
    model_name  VARCHAR(64) COMMENT 'assistant 消息的生成模型',
    tokens      BIGINT      DEFAULT 0 COMMENT '该轮 token 消耗',
    create_time DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_session_seq (session_id, seq) COMMENT '并发兜底：同会话 seq 唯一',
    KEY idx_session_seq (session_id, seq)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT 'Agent 会话消息';

-- ============================================================
-- 种子数据：按需修改 base_url / api_key / model_name 后使用
-- ============================================================
-- INSERT INTO agent_model_config (config_name, user_id, protocol_type, base_url, api_key, model_name, temperature, max_tokens)
-- VALUES ('glm-4.7 配置', 'xiaofuge', 'openai', 'https://open.bigmodel.cn/api/paas/v4', '你的APIKey', 'glm-4.7', 0.70, 4096);
-- INSERT INTO agent_model_config (config_name, user_id, protocol_type, base_url, api_key, model_name, temperature, max_tokens)
-- VALUES ('deepseek-chat 配置', 'xiaofuge', 'openai', 'https://api.deepseek.com/v1', '你的APIKey', 'deepseek-chat', 0.70, 4096);
