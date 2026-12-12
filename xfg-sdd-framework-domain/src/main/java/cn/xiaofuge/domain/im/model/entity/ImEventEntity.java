package cn.xiaofuge.domain.im.model.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

/**
 * 下行事件实体（推送 / 回执统一信封，纯 POJO 不含 Netty 类型）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ImEventEntity {

    /** 事件类型（MSG_CREATED / AGENT_TRIGGERED / MSG_SYNC_DELTA / MEMBER_JOINED / ERROR / PONG） */
    private String type;

    /** 事件负载 */
    private Map<String, Object> payload;

    public static ImEventEntity of(String type, Map<String, Object> payload) {
        return ImEventEntity.builder().type(type).payload(payload).build();
    }

}
