package cn.xiaofuge.ai.domain.agent.service.loop;

import cn.xiaofuge.ai.domain.agent.adapter.port.IAiModelPort;
import cn.xiaofuge.ai.domain.agent.model.entity.ChatResponseEntity;
import cn.xiaofuge.ai.domain.agent.model.entity.MessageEntity;
import cn.xiaofuge.ai.domain.agent.model.entity.ModelInvokeEntity;
import cn.xiaofuge.ai.domain.agent.model.entity.ToolCallEntity;
import cn.xiaofuge.ai.domain.agent.model.valobj.MessageRoleEnumVO;
import cn.xiaofuge.ai.domain.agent.service.tool.AgentToolbox;
import cn.xiaofuge.ai.types.enums.ResponseCode;
import cn.xiaofuge.ai.types.exception.AppException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Agent Loop 服务
 * <p>
 * Loop 三不变量（固化自 ToyHarness 精髓）：
 * 1. assistant(tool_calls) 原样入上下文，不做任何改写
 * 2. 工具观察结果按 tool_call_id 对齐回填
 * 3. "执行权在宿主、异常也是观察"：工具执行异常转为观察文本，Loop 不中断
 */
@Slf4j
@Service
public class AgentLoopService {

    private final IAiModelPort aiModelPort;
    private final AgentToolbox agentToolbox;

    @Value("${agent.loop.max-rounds:10}")
    private int maxRounds;

    public AgentLoopService(IAiModelPort aiModelPort, AgentToolbox agentToolbox) {
        this.aiModelPort = aiModelPort;
        this.agentToolbox = agentToolbox;
    }

    /**
     * 驱动模型-工具循环，直至模型给出无工具调用的最终回复或触发步数熔断
     */
    public ChatResponseEntity run(ModelInvokeEntity invoke) {
        return run(invoke, null);
    }

    /**
     * 流式驱动模型-工具循环：每轮模型生成的文本增量经 onDelta 外推，
     * 工具执行与观察回填逻辑与同步版完全一致。
     * @param invoke 模型调用实体
     * @param onDelta 文本增量回调（null 则退化为同步调用）
     */
    public ChatResponseEntity run(ModelInvokeEntity invoke, Consumer<String> onDelta) {
        List<MessageEntity> messages = new ArrayList<>(invoke.getMessages());
        long totalTokens = 0L;

        for (int round = 1; round <= maxRounds; round++) {
            ModelInvokeEntity roundInvoke = ModelInvokeEntity.builder()
                    .modelConfig(invoke.getModelConfig())
                    .systemPrompt(invoke.getSystemPrompt())
                    .messages(messages)
                    .tools(invoke.getTools())
                    .build();

            ChatResponseEntity response = (null == onDelta)
                    ? aiModelPort.call(roundInvoke)
                    : aiModelPort.stream(roundInvoke, onDelta);
            if (null != response.getTotalTokens()) {
                totalTokens += response.getTotalTokens();
            }

            // 无工具调用 → 最终回复，退出 Loop
            if (null == response.getToolCalls() || response.getToolCalls().isEmpty()) {
                return ChatResponseEntity.builder()
                        .content(response.getContent())
                        .modelName(response.getModelName())
                        .totalTokens(totalTokens)
                        .rounds(round)
                        .build();
            }

            // 不变量1：assistant(tool_calls) 原样入上下文
            messages.add(MessageEntity.builder()
                    .role(MessageRoleEnumVO.ASSISTANT)
                    .text(response.getContent())
                    .toolCalls(response.getToolCalls())
                    .build());

            // 不变量2/3：执行工具并按 tool_call_id 回填观察（异常由工具箱转为观察文本）
            for (ToolCallEntity toolCall : response.getToolCalls()) {
                log.info("Agent Loop 第 {} 轮执行工具: {} args={}", round, toolCall.getName(), toolCall.getArguments());
                String observation = agentToolbox.execute(toolCall.getName(), toolCall.getArguments());
                messages.add(MessageEntity.toolObservation(toolCall.getId(), toolCall.getName(), observation));
            }
        }

        // 步数熔断
        throw new AppException(ResponseCode.UN_ERROR.getCode(), "Agent Loop 超过最大轮次 " + maxRounds);
    }

}
