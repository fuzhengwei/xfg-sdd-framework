package cn.xiaofuge.domain.im.service;

import cn.xiaofuge.domain.im.model.entity.ImEventEntity;
import cn.xiaofuge.domain.im.model.entity.SocketCommandEntity;
import cn.xiaofuge.domain.im.model.valobj.MemberIdVO;

/**
 * Socket 入站业务分发契约（domain 定义）
 * <p>
 * infrastructure/socket 的 Netty handler 解码后转调本接口，实现只做
 * 业务分发（等价于 trigger 的转发角色），不做连接管理。
 * 该方法运行于业务线程池，可执行阻塞 IO。
 */
public interface IImSocketService {

    /**
     * 分发上行指令（MSG_SEND / MSG_SYNC / PING）
     *
     * @param command   解码后的指令
     * @param principal 握手鉴权得到的成员身份
     * @return 下行回执事件
     */
    ImEventEntity dispatch(SocketCommandEntity command, MemberIdVO principal);

}
