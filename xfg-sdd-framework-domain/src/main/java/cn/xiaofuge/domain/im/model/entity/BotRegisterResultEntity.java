package cn.xiaofuge.domain.im.model.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Bot 注册结果实体（Bot Token 明文仅在注册响应中出现一次）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BotRegisterResultEntity {

    /** Bot 标识 */
    private String botId;

    /** Bot Token 明文（仅注册时返回，库内只存 SHA-256 哈希） */
    private String botToken;

}
