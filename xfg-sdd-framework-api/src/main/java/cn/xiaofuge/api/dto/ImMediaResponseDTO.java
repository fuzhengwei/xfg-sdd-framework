package cn.xiaofuge.api.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * IM 媒体上传响应 DTO（图片/文件统一上传入口）
 * <p>
 * 约定：上传后返回相对 URL，客户端将其组装进消息 content——
 * IMAGE / FILE 消息的 content 统一为 JSON：{"url":"...","name":"...","size":123}
 * （旧式纯 URL 文本按 URL 兜底解析，保证前向兼容）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ImMediaResponseDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 媒体访问地址（相对路径，如 /media/202612/uuid.png） */
    private String url;

    /** 原始文件名（已做安全清洗） */
    private String name;

    /** 文件字节数 */
    private Long size;

    /** 媒体类别：IMAGE / FILE */
    private String mediaType;

}
