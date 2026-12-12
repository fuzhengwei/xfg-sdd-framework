package cn.xiaofuge.cases.im.factory;

import cn.bugstack.wrench.design.framework.tree.StrategyHandler;
import cn.xiaofuge.cases.im.node.RootNode;
import cn.xiaofuge.domain.im.model.entity.ConversationEntity;
import cn.xiaofuge.domain.im.model.entity.MessageCommandEntity;
import cn.xiaofuge.domain.im.model.entity.MessageEntity;
import org.springframework.stereotype.Service;

import jakarta.annotation.Resource;

/**
 * IM 发消息用例流程工厂
 * <p>
 * 提供流程入口（根节点策略处理器）与动态上下文（跨节点传递中间产物）。
 * 流程：RootNode → ImValidateMemberNode → ImAppendMessageNode → ImDispatchNode（结束）
 */
@Service
public class DefaultImMessageCaseFactory {

    @Resource(name = "imMessageRootNode")
    private RootNode rootNode;

    /**
     * 获取流程处理器（根节点）
     */
    public StrategyHandler<MessageCommandEntity, DynamicContext, MessageEntity> strategyHandler() {
        return rootNode;
    }

    /**
     * 动态上下文：承载流程执行中的共享数据
     */
    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    @lombok.EqualsAndHashCode(callSuper = false)
    public static class DynamicContext extends cn.bugstack.wrench.design.framework.tree.DynamicContext {

        /** 校验通过的会话（ImValidateMemberNode 产出） */
        private ConversationEntity conversation;

        /** 落库后的消息（ImAppendMessageNode 产出） */
        private MessageEntity message;

    }

}
