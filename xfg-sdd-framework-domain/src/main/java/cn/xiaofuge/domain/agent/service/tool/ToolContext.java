package cn.xiaofuge.domain.agent.service.tool;

import lombok.Builder;
import lombok.Getter;

/**
 * 工具执行上下文（宿主显式传递，模型不可伪造）
 * <p>
 * 业务工具的第一要务是数据归属——"查我的订单"必须以当前登录用户身份过滤。
 * userId 由宿主（case 编排层）从登录态带入，随 ToolContext 显式下传到工具，
 * 绝不通过提示词让模型自行传参（那等于把数据权限交给模型）。
 * <p>
 * 场景（scenario）用于工具白名单校验：工具箱按 yml 配置的"场景 → 工具清单"
 * 判定本次调用是否放行，模型只能路由到当前场景开放的工具。
 */
@Getter
public class ToolContext {

    /** 当前登录用户 ID（数据归属过滤的权威来源） */
    private final String userId;

    /** 当前会话场景（coding / customer_service 等，决定可用工具白名单） */
    private final String scenario;

    @Builder
    private ToolContext(String userId, String scenario) {
        this.userId = userId;
        this.scenario = scenario;
    }

    /** 无身份上下文（编码等无数据归属场景的兼容构造） */
    public static ToolContext anonymous(String scenario) {
        return ToolContext.builder().userId(null).scenario(scenario).build();
    }

}
