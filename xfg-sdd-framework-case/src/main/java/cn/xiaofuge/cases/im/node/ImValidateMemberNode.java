package cn.xiaofuge.cases.im.node;

import cn.bugstack.wrench.design.framework.tree.StrategyHandler;
import cn.xiaofuge.cases.im.AbstractImMessageCaseSupport;
import cn.xiaofuge.cases.im.factory.DefaultImMessageCaseFactory;
import cn.xiaofuge.domain.im.model.entity.ConversationEntity;
import cn.xiaofuge.domain.im.model.entity.MessageCommandEntity;
import cn.xiaofuge.domain.im.model.entity.MessageEntity;
import cn.xiaofuge.domain.im.model.valobj.MemberIdVO;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 成员校验节点 —— 会话存在性 + 发送者成员资格双重校验（存在性不泄露）
 */
@Slf4j
@Service("imValidateMemberNode")
public class ImValidateMemberNode extends AbstractImMessageCaseSupport {

    @Resource(name = "imAppendMessageNode")
    private ImAppendMessageNode appendMessageNode;

    @Override
    protected MessageEntity doApply(MessageCommandEntity requestParameter,
                                    DefaultImMessageCaseFactory.DynamicContext dynamicContext) throws Exception {
        ConversationEntity conversation = imConversationService.requireMemberConversation(
                requestParameter.getConversationId(),
                MemberIdVO.builder()
                        .id(requestParameter.getSenderId())
                        .type(requestParameter.getSenderType())
                        .build());
        dynamicContext.setConversation(conversation);
        return router(requestParameter, dynamicContext);
    }

    @Override
    public StrategyHandler<MessageCommandEntity, DefaultImMessageCaseFactory.DynamicContext, MessageEntity> get(
            MessageCommandEntity requestParameter, DefaultImMessageCaseFactory.DynamicContext dynamicContext) {
        return appendMessageNode;
    }

}
