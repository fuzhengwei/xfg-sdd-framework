package cn.xiaofuge.cases;

import cn.xiaofuge.domain.im.model.entity.MessageCommandEntity;
import cn.xiaofuge.domain.im.model.entity.MessageEntity;

/**
 * IM 发消息用例服务接口（定义在 cases 根包，脚手架标准命名）
 */
public interface IImMessageCaseService {

    /**
     * 发送消息：wrench 策略树编排
     * （成员校验 → 追加消息/seq 分配 → 在线广播 + Agent 触发判定）
     *
     * @return 落库后的完整消息（含服务端 seq）
     */
    MessageEntity send(MessageCommandEntity command);

}
