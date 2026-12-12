-- ============================================================
-- IM 通用消息服务（im 域）建表脚本
-- 关联设计：docs/design/im-service-design.md
-- 主键约定：会话 / 消息流成员等业务主键为 VARCHAR(64)（对齐工程 sessionId/orderNo 风格）
-- ============================================================

CREATE TABLE IF NOT EXISTS im_friend (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id VARCHAR(64) NOT NULL COMMENT '申请方用户ID',
  friend_id VARCHAR(64) NOT NULL COMMENT '接收方用户ID',
  status VARCHAR(16) NOT NULL COMMENT 'PENDING/ACCEPTED/REJECTED/DELETED',
  apply_note VARCHAR(128) DEFAULT NULL COMMENT '申请备注',
  remark VARCHAR(32) DEFAULT NULL COMMENT '好友备注（存储方视角）',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE KEY uk_user_friend (user_id, friend_id)
) COMMENT 'IM 好友关系';

CREATE TABLE IF NOT EXISTS im_conversation (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  conversation_id VARCHAR(64) NOT NULL COMMENT '会话ID',
  type VARCHAR(16) NOT NULL COMMENT 'SINGLE/GROUP/AGENT',
  name VARCHAR(64) DEFAULT NULL COMMENT '会话名称（单聊为空）',
  owner_id VARCHAR(64) NOT NULL COMMENT '发起人用户ID',
  pair_key VARCHAR(128) DEFAULT NULL COMMENT '单聊去重键 min_max，群聊为 NULL',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uk_conversation_id (conversation_id),
  UNIQUE KEY uk_pair (pair_key)
) COMMENT 'IM 会话房间';

CREATE TABLE IF NOT EXISTS im_conversation_member (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  conversation_id VARCHAR(64) NOT NULL COMMENT '会话ID',
  member_id VARCHAR(64) NOT NULL COMMENT 'USER=userId / BOT=botId',
  member_type VARCHAR(8) NOT NULL COMMENT 'USER/BOT',
  role VARCHAR(16) NOT NULL DEFAULT 'MEMBER' COMMENT 'OWNER/ADMIN/MEMBER',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uk_conv_member (conversation_id, member_id, member_type)
) COMMENT '会话成员（人与 Bot 一视同仁）';

CREATE TABLE IF NOT EXISTS im_message (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  conversation_id VARCHAR(64) NOT NULL COMMENT '会话ID',
  seq BIGINT NOT NULL COMMENT '会话内单调递增，唯一事实序号',
  sender_id VARCHAR(64) NOT NULL COMMENT '发送者标识',
  sender_type VARCHAR(8) NOT NULL COMMENT 'USER/BOT',
  msg_type VARCHAR(16) NOT NULL DEFAULT 'TEXT' COMMENT 'TEXT/IMAGE/FILE/SYSTEM',
  content TEXT NOT NULL COMMENT '消息内容',
  reply_to_seq BIGINT DEFAULT NULL COMMENT '引用消息 seq',
  req_id VARCHAR(64) DEFAULT NULL COMMENT '客户端幂等请求 ID',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uk_conversation_seq (conversation_id, seq),
  UNIQUE KEY uk_req_id (conversation_id, req_id),
  KEY idx_conv_seq (conversation_id, seq)
) COMMENT 'IM 消息流（唯一事实来源）';

CREATE TABLE IF NOT EXISTS im_bot (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  bot_id VARCHAR(64) NOT NULL COMMENT '对外 Bot 标识',
  owner_user_id VARCHAR(64) NOT NULL COMMENT '注册人用户ID',
  name VARCHAR(64) NOT NULL COMMENT 'Bot 名称（@提及匹配目标）',
  endpoint_desc VARCHAR(128) DEFAULT NULL COMMENT '来源 harness 标注（如 deepseek-harness）',
  token_hash VARCHAR(128) NOT NULL COMMENT 'Bot Token SHA-256 摘要（明文不落库）',
  status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE' COMMENT 'ACTIVE/DISABLED',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uk_bot_id (bot_id)
) COMMENT 'Bot 注册表（外部 harness 接入身份）';

CREATE TABLE IF NOT EXISTS im_agent_binding (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  conversation_id VARCHAR(64) NOT NULL COMMENT '会话ID',
  bot_id VARCHAR(64) NOT NULL COMMENT 'Bot 标识',
  trigger_policy VARCHAR(16) NOT NULL DEFAULT 'AT_MENTION' COMMENT 'AT_MENTION/MANUAL/AUTO',
  status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE' COMMENT 'ACTIVE/DISABLED',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uk_conv_bot (conversation_id, bot_id)
) COMMENT '会话与 Bot 的绑定及触发策略';

CREATE TABLE IF NOT EXISTS im_bot_trigger (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  bot_id VARCHAR(64) NOT NULL COMMENT 'Bot 标识',
  conversation_id VARCHAR(64) NOT NULL COMMENT '会话ID',
  trigger_seq BIGINT NOT NULL COMMENT '触发消息在会话内的 seq',
  policy VARCHAR(16) NOT NULL COMMENT '命中的触发策略',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uk_bot_conv_seq (bot_id, conversation_id, trigger_seq),
  KEY idx_bot_id (bot_id, id)
) COMMENT 'Agent 触发事件流（持久事实，Agent 按 id 游标补拉）；WS AGENT_TRIGGERED 仅加速';
