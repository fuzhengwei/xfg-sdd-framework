package cn.xiaofuge.cases.im;

import cn.bugstack.wrench.design.framework.tree.AbstractMultiThreadStrategyRouter;
import cn.xiaofuge.cases.im.factory.DefaultImMessageCaseFactory;
import cn.xiaofuge.domain.im.model.entity.MessageCommandEntity;
import cn.xiaofuge.domain.im.model.entity.MessageEntity;
import cn.xiaofuge.domain.im.service.IImBotService;
import cn.xiaofuge.domain.im.service.IImConversationService;
import cn.xiaofuge.domain.im.service.IImMessageService;
import cn.xiaofuge.domain.im.adapter.port.IImPushPort;
import jakarta.annotation.Resource;

/**
 * IM 发消息用例节点抽象骨架
 * <p>
 * 承接 wrench 策略树编排（AbstractMultiThreadStrategyRouter）：
 * 统一持有各节点共用的领域服务与推送 Port，具体节点继承本类，
 * 在 doApply 中调用领域能力、在 get 中路由下一节点。
 */
public abstract class AbstractImMessageCaseSupport extends
        AbstractMultiThreadStrategyRouter<MessageCommandEntity, DefaultImMessageCaseFactory.DynamicContext, MessageEntity> {

    /** 会话领域服务（成员 / 权限校验） */
    @Resource
    protected IImConversationService imConversationService;

    /** 消息领域服务（seq 分配 / 幂等落库） */
    @Resource
    protected IImMessageService imMessageService;

    /** Bot 领域服务（触发策略判定） */
    @Resource
    protected IImBotService imBotService;

    /** 下行推送防腐层（在线广播） */
    @Resource
    protected IImPushPort imPushPort;

    @Override
    protected void multiThread(MessageCommandEntity requestParameter,
                               DefaultImMessageCaseFactory.DynamicContext dynamicContext) {
        // 本用例为串行编排，无并行分支
    }

}
