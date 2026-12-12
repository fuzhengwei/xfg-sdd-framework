package cn.xiaofuge.domain.im.model.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

/**
 * Socket 上行指令实体（Netty 入站解码产物，纯 POJO 不含 Netty 类型）
 * <p>
 * 协议信封：{ "type": "MSG_SEND", "reqId": "...", "payload": { ... } }
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SocketCommandEntity {

    /** 指令类型（MSG_SEND / MSG_SYNC / PING） */
    private String type;

    /** 客户端请求 ID（用于回执关联与幂等） */
    private String reqId;

    /** 指令负载 */
    private Map<String, Object> payload;

}
