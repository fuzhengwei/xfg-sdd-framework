-- ============================================================
-- 认证域初始化脚本（MySQL）
-- 数据库：xfg_sdd_framework
-- @author xiaofuge（风格）
-- ============================================================

-- 用户表
CREATE TABLE IF NOT EXISTS `user` (
    `id`          bigint       NOT NULL AUTO_INCREMENT COMMENT '自增主键',
    `user_id`     varchar(64)  NOT NULL COMMENT '业务用户ID',
    `username`    varchar(64)  NOT NULL COMMENT '登录名',
    `password`    varchar(100) DEFAULT NULL COMMENT '登录密码（BCrypt 密文）',
    `phone`       varchar(20)  DEFAULT NULL COMMENT '手机号',
    `nickname`    varchar(64)  DEFAULT NULL COMMENT '昵称',
    `status`      varchar(16)  NOT NULL DEFAULT 'NORMAL' COMMENT '状态：NORMAL/DISABLED/LOCKED',
    `create_time` datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_username` (`username`),
    UNIQUE KEY `uk_user_id` (`user_id`),
    UNIQUE KEY `uk_phone` (`phone`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '用户表';

-- 登录日志表
CREATE TABLE IF NOT EXISTS `auth_login_log` (
    `id`          bigint       NOT NULL AUTO_INCREMENT COMMENT '自增主键',
    `user_id`     varchar(64)  DEFAULT NULL COMMENT '业务用户ID（登录失败时可能为空）',
    `username`    varchar(128) DEFAULT NULL COMMENT '登录名 / 手机号（尝试标识）',
    `login_type`  varchar(32)  NOT NULL COMMENT '登录方式：password/sms/social_wechat/qrcode',
    `ip`          varchar(64)  DEFAULT NULL COMMENT '客户端 IP',
    `result`      varchar(16)  NOT NULL COMMENT '结果：SUCCESS/FAIL',
    `fail_reason` varchar(128) DEFAULT NULL COMMENT '失败原因',
    `create_time` datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    KEY `idx_user_id` (`user_id`),
    KEY `idx_username` (`username`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '登录日志表';

-- 社交账号绑定表（二期启用，提前建表）
CREATE TABLE IF NOT EXISTS `user_social_binding` (
    `id`          bigint       NOT NULL AUTO_INCREMENT COMMENT '自增主键',
    `user_id`     varchar(64)  NOT NULL COMMENT '业务用户ID',
    `platform`    varchar(32)  NOT NULL COMMENT '平台：WECHAT_MP/WECHAT_MINI/...',
    `open_id`     varchar(128) NOT NULL COMMENT '平台内唯一标识',
    `union_id`    varchar(128) DEFAULT NULL COMMENT '平台 UnionID',
    `create_time` datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_platform_openid` (`platform`, `open_id`),
    KEY `idx_user_id` (`user_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '社交账号绑定表';
