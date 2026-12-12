package cn.xiaofuge.domain.im.adapter.port;

import cn.xiaofuge.domain.im.model.entity.ImEventEntity;
import cn.xiaofuge.domain.im.model.valobj.MemberIdVO;

import java.util.List;

/**
 * IM 下行推送防腐层 Port（domain 定义、infrastructure Netty 封装实现）
 * <p>
 * domain 只表达"向哪些成员推什么事件"，连接管理 / 编解码 / 心跳全部留在
 * infrastructure/socket；成员离线时实现应静默忽略（客户端靠 seq 游标补拉）。
 */
public interface IImPushPort {

    /**
     * 向单个成员推送事件
     */
    void push(MemberIdVO member, ImEventEntity event);

    /**
     * 向成员集合广播事件（可排除发送者，多端登录场景建议不排除）
     */
    void broadcast(List<MemberIdVO> members, ImEventEntity event, MemberIdVO exclude);

    /**
     * 向指定 Bot 的在线连接投递事件（AGENT_TRIGGERED 专用）
     */
    void sendToBot(String botId, ImEventEntity event);

    /**
     * 成员是否在线（有任一活跃连接即视为在线）
     */
    boolean isOnline(MemberIdVO member);

}
