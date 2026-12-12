package cn.xiaofuge.infrastructure.dao;

import cn.xiaofuge.infrastructure.dao.po.ImAgentBindingPO;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

/**
 * IM Agent 绑定 DAO
 */
@Mapper
public interface IImAgentBindingDao {

    /** 新增绑定 */
    void insert(ImAgentBindingPO bindingPO);

    /** 查询会话绑定的全部 Agent */
    List<ImAgentBindingPO> queryBindingsByConversation(String conversationId);

    /** 查询 Bot 被绑定到的全部会话（Bot 自查订阅面用） */
    List<ImAgentBindingPO> queryBindingsByBot(String botId);

}
