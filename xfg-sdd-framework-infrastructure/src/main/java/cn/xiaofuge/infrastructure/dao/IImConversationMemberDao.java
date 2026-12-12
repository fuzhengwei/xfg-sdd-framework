package cn.xiaofuge.infrastructure.dao;

import cn.xiaofuge.infrastructure.dao.po.ImConversationMemberPO;
import org.apache.ibatis.annotations.Mapper;

/**
 * IM 会话成员 DAO
 */
@Mapper
public interface IImConversationMemberDao {

    /** 新增成员 */
    void insert(ImConversationMemberPO memberPO);

    /** 查询会话全部成员 */
    java.util.List<ImConversationMemberPO> queryMembers(String conversationId);

    /** 查询单个成员 */
    ImConversationMemberPO queryMember(ImConversationMemberPO queryPO);

}
