package cn.xiaofuge.api.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * IM WS 握手票据 DTO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ImWsTicketResponseDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 一次性握手票据（60s 有效，用后即焚） */
    private String ticket;

    /** WebSocket 地址（相对，如 /im/ws） */
    private String wsPath;

    /** Netty WS 独立监听端口（配置 im.netty.port 下发，客户端不写死） */
    private Integer wsPort;

}
