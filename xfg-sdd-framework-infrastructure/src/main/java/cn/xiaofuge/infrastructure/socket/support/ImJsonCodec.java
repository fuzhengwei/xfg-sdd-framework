package cn.xiaofuge.infrastructure.socket.support;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONException;

/**
 * IM socket 协议 JSON 编解码（fastjson 兼容 API，仅 infrastructure 内使用）
 */
public final class ImJsonCodec {

    private ImJsonCodec() {
    }

    /**
     * 上行指令反序列化（失败返回 null，交由调用方回 ERROR 事件）
     */
    public static <T> T parse(String text, Class<T> clazz) {
        try {
            return JSON.parseObject(text, clazz);
        } catch (JSONException e) {
            return null;
        }
    }

    /**
     * 下行事件序列化
     */
    public static String toJson(Object event) {
        return JSON.toJSONString(event);
    }

}
