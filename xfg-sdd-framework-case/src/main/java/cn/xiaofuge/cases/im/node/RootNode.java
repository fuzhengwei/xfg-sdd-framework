package cn.xiaofuge.cases.im.node;

import cn.bugstack.wrench.design.framework.tree.StrategyHandler;
import cn.xiaofuge.cases.im.AbstractImMessageCaseSupport;
import cn.xiaofuge.cases.im.factory.DefaultImMessageCaseFactory;
import cn.xiaofuge.domain.im.model.entity.MessageCommandEntity;
import cn.xiaofuge.domain.im.model.entity.MessageEntity;
import cn.xiaofuge.domain.im.model.valobj.MemberIdVO;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 根节点 —— IM 发消息用例流程入口
 */
@Slf4j
@Service("imMessageRootNode")
public class RootNode extends AbstractImMessageCaseSupport {

    @Resource(name = "imValidateMemberNode")
    private ImValidateMemberNode validateMemberNode;

    @Override
    protected MessageEntity doApply(MessageCommandEntity requestParameter,
                                    DefaultImMessageCaseFactory.DynamicContext dynamicContext) throws Exception {
        log.info("IM 发消息编排 RootNode. conversationId={} sender={}",
                requestParameter.getConversationId(), requestParameter.getSenderId());
        return router(requestParameter, dynamicContext);
    }

    @Override
    public StrategyHandler<MessageCommandEntity, DefaultImMessageCaseFactory.DynamicContext, MessageEntity> get(
            MessageCommandEntity requestParameter, DefaultImMessageCaseFactory.DynamicContext dynamicContext) {
        return validateMemberNode;
    }

}
