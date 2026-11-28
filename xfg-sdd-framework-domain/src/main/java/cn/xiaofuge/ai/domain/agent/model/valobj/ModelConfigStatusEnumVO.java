package cn.xiaofuge.ai.domain.agent.model.valobj;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 模型配置状态枚举值对象
 */
@Getter
@AllArgsConstructor
public enum ModelConfigStatusEnumVO {

    ENABLE("enable", "启用"),
    DISABLE("disable", "停用"),
    ;

    private final String code;
    private final String desc;

}
