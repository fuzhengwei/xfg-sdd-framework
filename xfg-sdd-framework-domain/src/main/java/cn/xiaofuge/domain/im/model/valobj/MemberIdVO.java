package cn.xiaofuge.domain.im.model.valobj;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 统一成员标识值对象
 * <p>
 * USER 的 id = auth 域 userId；BOT 的 id = im_bot.bot_id。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MemberIdVO {

    /** 成员标识（USER=userId / BOT=botId） */
    private String id;

    /** 成员类型 */
    private MemberTypeEnumVO type;

    /** Redis/内存路由键（type:id） */
    public String routeKey() {
        return type.getCode() + ":" + id;
    }

}
