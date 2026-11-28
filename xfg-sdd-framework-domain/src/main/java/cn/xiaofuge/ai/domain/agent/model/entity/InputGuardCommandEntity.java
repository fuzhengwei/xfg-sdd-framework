package cn.xiaofuge.ai.domain.agent.model.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 输入护栏命令实体
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InputGuardCommandEntity implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 用户输入 */
    private String input;

}
