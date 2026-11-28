package cn.xiaofuge.ai.domain.agent.model.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 工具调用请求实体
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ToolCallEntity implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 工具调用ID */
    private String id;

    /** 工具名称 */
    private String name;

    /** 入参 JSON */
    private String arguments;

}
