package cn.xiaofuge.infrastructure.dao;

import cn.xiaofuge.infrastructure.dao.po.ImFriendPO;
import org.apache.ibatis.annotations.Mapper;

/**
 * IM 好友关系 DAO
 */
@Mapper
public interface IImFriendDao {

    /** 查询单条关系记录（原始行，user_id=申请方） */
    ImFriendPO queryFriend(ImFriendPO queryPO);

    /** 新增关系记录 */
    void insert(ImFriendPO friendPO);

    /** 更新关系状态 */
    void updateStatus(ImFriendPO updatePO);

    /** 更新好友备注（存储方视角行） */
    void updateRemark(ImFriendPO updatePO);

    /** 我主动添加且已同意的好友 */
    java.util.List<ImFriendPO> queryAcceptedByUser(String userId);

    /** 添加我且已同意的好友 */
    java.util.List<ImFriendPO> queryAcceptedOfFriend(String userId);

    /** 发给我的待处理申请 */
    java.util.List<ImFriendPO> queryPendingReceived(String userId);

}
