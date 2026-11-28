package cn.xiaofuge.ai.domain.agent.service.guard.filter;

import cn.bugstack.wrench.design.framework.link.model2.handler.ILogicHandler;
import cn.xiaofuge.ai.domain.agent.model.entity.InputGuardCommandEntity;
import cn.xiaofuge.ai.domain.agent.service.guard.AgentGuardChainFactory;
import cn.xiaofuge.ai.types.enums.ResponseCode;
import cn.xiaofuge.ai.types.exception.AppException;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * 输入长度护栏过滤器
 */
@Component
public class InputLengthGuardFilter implements ILogicHandler<
        InputGuardCommandEntity, AgentGuardChainFactory.InputGuardContext, Boolean> {

    @Value("${agent.guard.max-input-length:2000}")
    private int maxInputLength;

    @Override
    public Boolean apply(InputGuardCommandEntity requestParameter,
                         AgentGuardChainFactory.InputGuardContext dynamicContext) throws Exception {
        String input = requestParameter.getInput();
        if (StringUtils.isBlank(input)) {
            throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(), "输入内容不能为空");
        }
        if (input.length() > maxInputLength) {
            throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(),
                    "输入超过最大长度限制 " + maxInputLength);
        }
        // 放行 → 交给下一个护栏节点
        return next(requestParameter, dynamicContext);
    }

}
