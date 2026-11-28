package cn.xiaofuge.ai.domain.agent.service.tool;

import cn.xiaofuge.ai.domain.agent.service.tool.AbstractAgentTool;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Agent 工具箱（工具注册中心）
 * <p>
 * Spring 构造器注入自动收集容器中所有 AgentTool 实现（bean 名为 key）。
 * "执行权在宿主"：工具执行由工具箱统一调度，模型只能通过名称+入参间接使用；
 * "异常也是观察"：工具执行异常不中断 Loop，而是转为观察结果文本回传给模型。
 */
@Slf4j
@Component
public class AgentToolbox {

    private final Map<String, AbstractAgentTool> toolGroup;

    public AgentToolbox(Map<String, AbstractAgentTool> toolGroup) {
        this.toolGroup = toolGroup;
    }

    /**
     * 开放给模型的工具清单
     */
    public List<AbstractAgentTool> listTools() {
        return new ArrayList<>(toolGroup.values());
    }

    /**
     * 按名称执行工具；任何异常都转为观察结果文本
     */
    public String execute(String toolName, String arguments) {
        AbstractAgentTool tool = toolGroup.get(toolName);
        if (null == tool) {
            return "工具不存在: " + toolName + "，可用工具: " + toolGroup.keySet();
        }
        try {
            return tool.execute(arguments);
        } catch (Exception e) {
            log.warn("工具执行异常，转为观察结果回传. tool={} args={}", toolName, arguments, e);
            return "工具执行异常: " + e.getMessage();
        }
    }

}
