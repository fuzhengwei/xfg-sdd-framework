package cn.xiaofuge.cases.im.node;

import cn.bugstack.wrench.design.framework.tree.StrategyHandler;
import cn.xiaofuge.cases.im.AbstractImMessageCaseSupport;
import cn.xiaofuge.cases.im.factory.DefaultImMessageCaseFactory;
import cn.xiaofuge.domain.im.model.entity.ImEventEntity;
import cn.xiaofuge.domain.im.model.entity.MessageCommandEntity;
import cn.xiaofuge.domain.im.model.entity.MessageEntity;
import cn.xiaofuge.domain.im.model.valobj.MemberIdVO;
import cn.xiaofuge.domain.im.service.socket.ImSocketService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * 分发节点（结束节点）—— 在线广播 MSG_CREATED + Agent 触发判定
 */
@Slf4j
@Service("imDispatchNode")
public class ImDispatchNode extends AbstractImMessageCaseSupport {

    @Override
    protected MessageEntity doApply(MessageCommandEntity requestParameter,
                                    DefaultImMessageCaseFactory.DynamicContext dynamicContext) throws Exception {
        MessageEntity message = dynamicContext.getMessage();
        // 1. 广播给会话全部成员（含发送者多端，客户端按 clientReqId 去重）
        List<MemberIdVO> memberIds = new ArrayList<>();
        imConversationService.listMembers(message.getConversationId())
                .forEach(member -> memberIds.add(MemberIdVO.builder()
                        .id(member.getMemberId())
                        .type(member.getMemberType())
                        .build()));
        imPushPort.broadcast(memberIds, ImSocketService.messageCreatedEvent(null, message), null);
        // 2. Agent 触发判定（平台归判定，执行归 harness）
        imBotService.triggerOnMessage(message);
        log.info("IM 消息分发完成. conversationId={} seq={} members={}",
                message.getConversationId(), message.getSeq(), memberIds.size());
        // 结束节点：直接返回结果
        return message;
    }

    @Override
    public StrategyHandler<MessageCommandEntity, DefaultImMessageCaseFactory.DynamicContext, MessageEntity> get(
            MessageCommandEntity requestParameter, DefaultImMessageCaseFactory.DynamicContext dynamicContext) {
        // 结束节点：返回默认处理器（约定）
        return defaultStrategyHandler;
    }

}
