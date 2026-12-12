package cn.xiaofuge.domain.im.model.aggregate;

import cn.xiaofuge.domain.im.model.entity.ConversationEntity;
import cn.xiaofuge.domain.im.model.entity.ConversationMemberEntity;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 会话聚合（会话 + 成员集合，权限校验的边界）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ConversationAggregate {

    /** 会话 */
    private ConversationEntity conversation;

    /** 成员集合 */
    private List<ConversationMemberEntity> members;

}
