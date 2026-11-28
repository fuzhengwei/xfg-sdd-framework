package cn.xiaofuge.ai.domain.agent.service.tool.impl;

import cn.xiaofuge.ai.domain.agent.service.tool.AbstractAgentTool;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * get_time 工具：获取宿主机当前本地时间（回答日期/时刻/间隔类问题的依据）
 */
@Component("get_time")
public class CurrentTimeAgentTool extends AbstractAgentTool {

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss EEEE");

    @Override
    public String name() {
        return "get_time";
    }

    @Override
    public String description() {
        return "获取当前本地时间。需要回答今天日期、几点、时间间隔时调用。";
    }

    @Override
    public String inputSchema() {
        return "{\"type\":\"object\",\"properties\":{}}";
    }

    @Override
    public String execute(String arguments) {
        return LocalDateTime.now().format(FORMATTER);
    }

}
