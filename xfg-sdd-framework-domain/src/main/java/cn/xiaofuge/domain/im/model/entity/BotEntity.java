package cn.xiaofuge.domain.im.model.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Bot 实体（外部 Agent Harness 的接入身份；Bot Token 明文只在注册时返回一次，库内存哈希）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BotEntity {

    /** Bot 标识（对外成员 ID） */
    private String botId;

    /** 注册人用户ID */
    private String ownerUserId;

    /** Bot 名称（@提及匹配目标） */
    private String name;

    /** 来源 harness 标注（如 deepseek-harness） */
    private String endpointDesc;

    /** 状态：ACTIVE / DISABLED */
    private String status;

}
