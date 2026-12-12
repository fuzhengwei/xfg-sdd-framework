package cn.xiaofuge.cases.im.node;

import cn.bugstack.wrench.design.framework.tree.StrategyHandler;
import cn.xiaofuge.cases.im.AbstractImMessageCaseSupport;
import cn.xiaofuge.cases.im.factory.DefaultImMessageCaseFactory;
import cn.xiaofuge.domain.im.model.entity.MessageCommandEntity;
import cn.xiaofuge.domain.im.model.entity.MessageEntity;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 追加消息节点 —— seq 条带锁分配 + 幂等落库
 */
@Slf4j
@Service("imAppendMessageNode")
public class ImAppendMessageNode extends AbstractImMessageCaseSupport {

    @Resource(name = "imDispatchNode")
    private ImDispatchNode dispatchNode;

    @Override
    protected MessageEntity doApply(MessageCommandEntity requestParameter,
                                    DefaultImMessageCaseFactory.DynamicContext dynamicContext) throws Exception {
        MessageEntity message = imMessageService.append(requestParameter);
        dynamicContext.setMessage(message);
        return router(requestParameter, dynamicContext);
    }

    @Override
    public StrategyHandler<MessageCommandEntity, DefaultImMessageCaseFactory.DynamicContext, MessageEntity> get(
            MessageCommandEntity requestParameter, DefaultImMessageCaseFactory.DynamicContext dynamicContext) {
        return dispatchNode;
    }

}
