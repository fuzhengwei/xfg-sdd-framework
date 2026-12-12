package cn.xiaofuge.cases.im;

import cn.xiaofuge.cases.IImMessageCaseService;
import cn.xiaofuge.cases.im.factory.DefaultImMessageCaseFactory;
import cn.xiaofuge.domain.im.model.entity.MessageCommandEntity;
import cn.xiaofuge.domain.im.model.entity.MessageEntity;
import cn.xiaofuge.types.exception.AppException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * IM 发消息用例编排服务
 * <p>
 * 只负责：工厂取流程入口 → 构建动态上下文 → 驱动策略树 → 异常统一收口（AppException 原样抛出）。
 */
@Slf4j
@Service
public class ImMessageCaseService implements IImMessageCaseService {

    private final DefaultImMessageCaseFactory imMessageCaseFactory;

    public ImMessageCaseService(DefaultImMessageCaseFactory imMessageCaseFactory) {
        this.imMessageCaseFactory = imMessageCaseFactory;
    }

    @Override
    public MessageEntity send(MessageCommandEntity command) {
        try {
            // 1. 取流程入口（根节点）
            var strategyHandler = imMessageCaseFactory.strategyHandler();

            // 2. 构建动态上下文
            DefaultImMessageCaseFactory.DynamicContext dynamicContext =
                    new DefaultImMessageCaseFactory.DynamicContext();

            // 3. 驱动策略树：RootNode → ValidateMember → AppendMessage → Dispatch（广播+触发）
            return strategyHandler.apply(command, dynamicContext);
        } catch (AppException e) {
            // 业务异常原样上抛，Trigger 统一转 Response
            throw e;
        } catch (Exception e) {
            log.error("IM 发消息用例编排异常. conversationId={}", command.getConversationId(), e);
            throw new AppException("0001", "发送消息流程异常", e);
        }
    }

}
