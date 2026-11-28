-- ============================================================
-- 交易服务建表脚本（库：xfg_sdd_framework）
-- 商品 / SKU / 订单 / 子单 / 流转日志 / 发货记录 / 兑换码码池 / 统一支付单
-- 金额单位统一为分（int），杜绝浮点
-- ============================================================

-- 商品（SPU）
CREATE TABLE IF NOT EXISTS `product` (
    `id`            BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '自增主键',
    `product_name`  VARCHAR(64)  NOT NULL COMMENT '商品名称',
    `description`   VARCHAR(256) NULL COMMENT '商品描述',
    `delivery_type` VARCHAR(32)  NOT NULL COMMENT '默认发货类型：virtual_code/virtual_rights/express',
    `status`        VARCHAR(16)  NOT NULL DEFAULT 'ON_SHELF' COMMENT '状态：ON_SHELF/OFF_SHELF',
    `create_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间'
) ENGINE = InnoDB COMMENT = '商品表';

-- SKU（定价 + 库存）
CREATE TABLE IF NOT EXISTS `product_sku` (
    `id`            BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '自增主键',
    `product_id`    BIGINT       NOT NULL COMMENT '所属商品 ID',
    `sku_name`      VARCHAR(64)  NOT NULL COMMENT '规格名称',
    `price`         INT          NOT NULL COMMENT '售价（分）',
    `market_price`  INT          NULL COMMENT '市场价（分）',
    `stock`         INT          NOT NULL DEFAULT 0 COMMENT '库存',
    `sales`         INT          NOT NULL DEFAULT 0 COMMENT '累计销量',
    `delivery_type` VARCHAR(32)  NOT NULL COMMENT '发货类型（SKU 可覆盖）',
    `create_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    INDEX `idx_product_id` (`product_id`)
) ENGINE = InnoDB COMMENT = 'SKU 表';

-- 交易订单（主单）
CREATE TABLE IF NOT EXISTS `trade_order` (
    `id`                   BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '自增主键',
    `order_no`             VARCHAR(32)  NOT NULL COMMENT '业务订单号',
    `user_id`              VARCHAR(64)  NOT NULL COMMENT '下单用户',
    `status`               INT          NOT NULL DEFAULT 10 COMMENT '状态：10 待支付/20 已支付/30 已发货/40 已完成/50 已取消/60 超时关闭',
    `product_count`        INT          NOT NULL COMMENT '商品总件数',
    `total_price`          INT          NOT NULL COMMENT '商品总价（分）',
    `discount_price`       INT          NOT NULL DEFAULT 0 COMMENT '优惠总额（分）',
    `pay_price`            INT          NOT NULL COMMENT '应付总额（分）',
    `pay_channel_code`     VARCHAR(32)  NULL COMMENT '支付渠道编码',
    `pay_merchant_order_id` VARCHAR(64) NULL COMMENT '关联支付商户单号',
    `pay_time`             DATETIME     NULL COMMENT '支付时间',
    `delivery_type`        VARCHAR(32)  NOT NULL COMMENT '发货类型',
    `delivery_time`        DATETIME     NULL COMMENT '发货时间',
    `close_time`           DATETIME     NULL COMMENT '取消/关闭时间',
    `remark`               VARCHAR(256) NULL COMMENT '备注',
    `create_time`          DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`          DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY `uk_order_no` (`order_no`),
    INDEX `idx_user_id` (`user_id`)
) ENGINE = InnoDB COMMENT = '交易订单表';

-- 订单子单（SKU 快照）
CREATE TABLE IF NOT EXISTS `trade_order_item` (
    `id`             BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '自增主键',
    `order_id`       BIGINT      NOT NULL COMMENT '订单 ID',
    `sku_id`         BIGINT      NOT NULL COMMENT 'SKU ID',
    `sku_name`       VARCHAR(64) NOT NULL COMMENT 'SKU 名称快照',
    `count`          INT         NOT NULL COMMENT '购买数量',
    `unit_price`     INT         NOT NULL COMMENT '下单时单价快照（分）',
    `discount_price` INT         NOT NULL DEFAULT 0 COMMENT '子单优惠分摊（分）',
    `pay_price`      INT         NOT NULL COMMENT '子单应付金额（分）',
    INDEX `idx_order_id` (`order_id`)
) ENGINE = InnoDB COMMENT = '订单子单表';

-- 订单状态流转日志
CREATE TABLE IF NOT EXISTS `trade_order_log` (
    `id`          BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '自增主键',
    `order_id`    BIGINT      NOT NULL COMMENT '订单 ID',
    `from_status` INT         NULL COMMENT '前置状态（首笔为 NULL）',
    `to_status`   INT         NOT NULL COMMENT '目标状态',
    `operator`    VARCHAR(64) NOT NULL COMMENT '操作人（用户/SYSTEM/CHANNEL:xxx）',
    `event`       VARCHAR(32) NOT NULL COMMENT '事件描述',
    `create_time` DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '流转时间',
    INDEX `idx_order_id` (`order_id`)
) ENGINE = InnoDB COMMENT = '订单状态流转日志表';

-- 发货记录（虚拟商品产物）
CREATE TABLE IF NOT EXISTS `trade_delivery` (
    `id`               BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '自增主键',
    `order_id`         BIGINT       NOT NULL COMMENT '订单 ID',
    `delivery_type`    VARCHAR(32)  NOT NULL COMMENT '发货类型',
    `delivery_content` VARCHAR(128) NOT NULL COMMENT '发货产物（兑换码/权益凭证/物流单号）',
    `status`           VARCHAR(16)  NOT NULL DEFAULT 'SUCCESS' COMMENT '状态：SUCCESS/FAILED',
    `deliver_time`     DATETIME     NOT NULL COMMENT '发货时间',
    `create_time`      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    INDEX `idx_order_id` (`order_id`)
) ENGINE = InnoDB COMMENT = '发货记录表';

-- 兑换码码池（预导入）
CREATE TABLE IF NOT EXISTS `trade_code_pool` (
    `id`          BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '自增主键',
    `code`        VARCHAR(64) NOT NULL COMMENT '兑换码',
    `status`      VARCHAR(16) NOT NULL DEFAULT 'UNUSED' COMMENT '状态：UNUSED/USED',
    `order_id`    BIGINT      NULL COMMENT '占用订单 ID',
    `take_time`   DATETIME    NULL COMMENT '出码时间',
    `create_time` DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    UNIQUE KEY `uk_code` (`code`),
    INDEX `idx_status` (`status`)
) ENGINE = InnoDB COMMENT = '兑换码码池表';

-- 统一支付单（独立支付域）
CREATE TABLE IF NOT EXISTS `payment_order` (
    `id`                BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '自增主键',
    `merchant_order_id` VARCHAR(64) NOT NULL COMMENT '商户单号（= 订单号，幂等键）',
    `user_id`           VARCHAR(64) NOT NULL COMMENT '业务侧用户',
    `amount`            INT         NOT NULL COMMENT '支付金额（分）',
    `channel_code`      VARCHAR(32) NOT NULL COMMENT '渠道编码：mock/wechat/alipay',
    `status`            INT         NOT NULL DEFAULT 0 COMMENT '状态：0 待支付/10 支付成功/20 已退款/30 已关闭',
    `channel_trade_no`  VARCHAR(64) NULL COMMENT '渠道交易号',
    `prepay_info`       VARCHAR(128) NULL COMMENT '渠道预支付参数',
    `expire_time`       DATETIME    NULL COMMENT '支付过期时间',
    `pay_time`          DATETIME    NULL COMMENT '支付时间',
    `create_time`       DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`       DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY `uk_merchant_order_id` (`merchant_order_id`)
) ENGINE = InnoDB COMMENT = '统一支付单表';

-- 测试数据：演示商品 + 100 枚兑换码
INSERT INTO `product` (`product_name`, `description`, `delivery_type`, `status`)
SELECT '星球年度会员', '知识星球一年期会员（虚拟商品自动发货）', 'virtual_code', 'ON_SHELF'
WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `product_name` = '星球年度会员');

INSERT INTO `product_sku` (`product_id`, `sku_name`, `price`, `market_price`, `stock`, `sales`, `delivery_type`)
SELECT p.`id`, '标准版', 9900, 19900, 100, 0, 'virtual_code'
FROM `product` p
WHERE p.`product_name` = '星球年度会员'
  AND NOT EXISTS (SELECT 1 FROM `product_sku` WHERE `product_id` = p.`id`);

INSERT INTO `trade_code_pool` (`code`, `status`)
SELECT CONCAT('XFG-', LPAD(n.idx, 6, '0'), '-', SUBSTRING(MD5(RAND()), 1, 8)), 'UNUSED'
FROM (
    SELECT a.N + b.N * 10 + c.N * 100 AS idx
    FROM (SELECT 0 AS N UNION SELECT 1 UNION SELECT 2 UNION SELECT 3 UNION SELECT 4 UNION SELECT 5
          UNION SELECT 6 UNION SELECT 7 UNION SELECT 8 UNION SELECT 9) a,
         (SELECT 0 AS N UNION SELECT 1 UNION SELECT 2 UNION SELECT 3 UNION SELECT 4 UNION SELECT 5
          UNION SELECT 6 UNION SELECT 7 UNION SELECT 8 UNION SELECT 9) b,
         (SELECT 0 AS N UNION SELECT 1 UNION SELECT 2 UNION SELECT 3 UNION SELECT 4 UNION SELECT 5
          UNION SELECT 6 UNION SELECT 7 UNION SELECT 8 UNION SELECT 9) c
) n
WHERE n.idx < 100
  AND NOT EXISTS (SELECT 1 FROM `trade_code_pool` WHERE `code` = CONCAT('XFG-', LPAD(n.idx, 6, '0'), '-', SUBSTRING(MD5(n.idx), 1, 8)))
  AND (SELECT COUNT(*) FROM `trade_code_pool`) = 0;

-- ============================================================
-- 支付通知留痕 + 重试任务表（对标 ruoyi pay_notify_task/pay_notify_log 合一模型）
-- 每次渠道回调先落一条留痕记录（WAITING），回调树执行成功闭环 SUCCESS；
-- 失败由定时任务按指数退避重试（1/2/4/8/16 分钟），超过上限标记 FAILED 放弃。
-- 重试执行复用回调树（验签幂等/状态机幂等/发货幂等三重保障）。
-- ============================================================
CREATE TABLE IF NOT EXISTS `pay_notify_task` (
    `id`              BIGINT       NOT NULL AUTO_INCREMENT COMMENT '自增主键',
    `channel_code`    VARCHAR(16)  NOT NULL COMMENT '渠道编码（mock/wechat/alipay）',
    `payload`         TEXT         NULL COMMENT '回调原始报文',
    `headers`         TEXT         NULL COMMENT '回调 HTTP 头 JSON（微信 V3 验签材料）',
    `status`          TINYINT      NOT NULL DEFAULT 0 COMMENT '0待处理/重试 1成功 2失败放弃',
    `retry_count`     INT          NOT NULL DEFAULT 0 COMMENT '已重试次数',
    `next_retry_time` DATETIME     NULL COMMENT '下次重试时间',
    `error_msg`       VARCHAR(512) NULL COMMENT '最近失败原因',
    `create_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间（首次回调时间）',
    `update_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_status_next_retry` (`status`, `next_retry_time`)
) ENGINE = InnoDB COMMENT = '支付通知留痕与重试任务表';

-- ============================================================
-- API 渠道商品配置表（drawio 虚拟商城「任意商品加入售卖」渠道维度拼图）
-- SKU 维度一对一（或按需扩展一对多）配置外部交付渠道：url/app_id/app_token/ext；
-- 发货类型 delivery_type=channel_api 的 SKU 由 ChannelApiDeliveryHandler 按 skuId
-- 读取本表配置，调外部 API 完成交付，API 响应 data 作为发货产物内容。
-- ============================================================
CREATE TABLE IF NOT EXISTS `product_channel` (
    `id`           BIGINT        NOT NULL AUTO_INCREMENT COMMENT '自增主键',
    `sku_id`       BIGINT        NOT NULL COMMENT '关联商品 SKU',
    `channel_name` VARCHAR(64)   NOT NULL COMMENT '渠道名称（如：某会员 API）',
    `api_url`      VARCHAR(256)  NOT NULL COMMENT '渠道交付 API 地址（POST）',
    `app_id`       VARCHAR(64)   NULL COMMENT '渠道应用 ID（请求头 X-App-Id）',
    `app_token`    VARCHAR(256)  NULL COMMENT '渠道凭据（请求头 X-App-Token）',
    `ext_json`     TEXT          NULL COMMENT '扩展配置 JSON（预留：超时/重试/参数模板）',
    `status`       VARCHAR(16)   NOT NULL DEFAULT 'ENABLE' COMMENT 'ENABLE 启用 / DISABLE 停用',
    `create_time`  DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`  DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_sku_id` (`sku_id`)
) ENGINE = InnoDB COMMENT = 'API 渠道商品配置表';

-- ============================================================
-- 交易售后单（仅退款，对标 ruoyi aftersale/PayRefund 合一模型）
-- 虚拟商品场景无货可退：C 端申请（APPLY）→ case 编排渠道退款 → SUCCESS/FAILED；
-- 退款成功订单流转 REFUNDED；同一订单同一时刻仅允许一张处理中的售后单。
-- ============================================================
CREATE TABLE IF NOT EXISTS `trade_aftersale` (
    `id`              BIGINT        NOT NULL AUTO_INCREMENT COMMENT '自增主键',
    `after_sale_no`   VARCHAR(32)   NOT NULL COMMENT '售后单号（幂等键）',
    `order_no`        VARCHAR(32)   NOT NULL COMMENT '关联订单号',
    `user_id`         VARCHAR(64)   NOT NULL COMMENT '申请用户',
    `refund_amount`   INT           NOT NULL COMMENT '退款金额（分）',
    `reason`          VARCHAR(256)  NULL COMMENT '退款原因',
    `status`          TINYINT       NOT NULL DEFAULT 10 COMMENT '10申请中 20已退款 30退款失败 40已拒绝',
    `refund_no`       VARCHAR(64)   NULL COMMENT '渠道退款单号',
    `fail_reason`     VARCHAR(512)  NULL COMMENT '失败原因',
    `refund_time`     DATETIME      NULL COMMENT '退款完成时间',
    `create_time`     DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '申请时间',
    `update_time`     DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_after_sale_no` (`after_sale_no`),
    KEY `idx_order_no` (`order_no`),
    KEY `idx_user_id` (`user_id`)
) ENGINE = InnoDB COMMENT = '交易售后单（仅退款）';

-- ============================================================
-- 优惠券（满减）+ 用户券 + 订单优惠快照（对标 ruoyi promotion/coupon 最小集）
-- 领券防超发：UPDATE coupon SET issued_count=issued_count+1 WHERE issued_count<total_count 条件更新；
-- 用券核销：下单成功后 user_coupon → USED 并回写订单号；trade_order 落 coupon_id/coupon_amount 快照。
-- ============================================================
CREATE TABLE IF NOT EXISTS `coupon` (
    `id`            BIGINT        NOT NULL AUTO_INCREMENT COMMENT '券 ID',
    `coupon_name`   VARCHAR(64)   NOT NULL COMMENT '券名称',
    `deduct_amount` INT           NOT NULL COMMENT '抵扣金额（分）',
    `min_spend`     INT           NOT NULL DEFAULT 0 COMMENT '使用门槛（分，0=无门槛）',
    `total_count`   INT           NOT NULL COMMENT '发放总量',
    `issued_count`  INT           NOT NULL DEFAULT 0 COMMENT '已发放数量',
    `valid_start`   DATETIME      NOT NULL COMMENT '生效时间',
    `valid_end`     DATETIME      NOT NULL COMMENT '失效时间',
    `status`        VARCHAR(16)   NOT NULL DEFAULT 'ENABLE' COMMENT 'ENABLE 发放中 / DISABLE 停发',
    `create_time`   DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`   DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`)
) ENGINE = InnoDB COMMENT = '优惠券（满减）';

CREATE TABLE IF NOT EXISTS `user_coupon` (
    `id`            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '用户券 ID',
    `user_id`       VARCHAR(64)  NOT NULL COMMENT '持有人',
    `coupon_id`     BIGINT       NOT NULL COMMENT '券 ID',
    `status`        TINYINT      NOT NULL DEFAULT 0 COMMENT '0未使用 1已使用 2已过期',
    `receive_time`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '领取时间',
    `use_time`      DATETIME     NULL COMMENT '核销时间',
    `used_order_no` VARCHAR(32)  NULL COMMENT '核销订单号（优惠快照关联）',
    PRIMARY KEY (`id`),
    KEY `idx_user_id` (`user_id`, `status`),
    KEY `idx_coupon_id` (`coupon_id`)
) ENGINE = InnoDB COMMENT = '用户优惠券';

ALTER TABLE trade_order
    ADD COLUMN coupon_id BIGINT NULL COMMENT '优惠券 ID（优惠快照）' AFTER discount_price,
    ADD COLUMN coupon_amount INT NOT NULL DEFAULT 0 COMMENT '券抵扣金额（分）' AFTER coupon_id;
