package cn.xiaofuge.domain.im.adapter.repository;

import cn.xiaofuge.domain.im.model.entity.FriendEntity;
import cn.xiaofuge.domain.im.model.valobj.FriendStatusEnumVO;

import java.util.List;

/**
 * IM 好友关系仓储接口（domain 定义、infrastructure 实现）
 */
public interface IImFriendRepository {

    /**
     * 查询单条关系记录（user_id 为申请方、friend_id 为接收方的原始行）
     *
     * @return 关系记录，不存在返回 null
     */
    FriendEntity queryFriend(String userId, String friendId);

    /**
     * 新增关系记录（好友申请）
     */
    void insertFriend(FriendEntity friend);

    /**
     * 更新关系状态
     */
    void updateStatus(String userId, String friendId, FriendStatusEnumVO status);

    /**
     * 更新好友备注（user_id=设置人视角行）
     */
    void updateRemark(String userId, String friendId, String remark);

    /**
     * 我主动添加且已同意的好友（user_id=me AND ACCEPTED）
     */
    List<FriendEntity> queryAcceptedByUser(String userId);

    /**
     * 添加我且已同意的好友（friend_id=me AND ACCEPTED）
     */
    List<FriendEntity> queryAcceptedOfFriend(String userId);

    /**
     * 发给我的待处理申请（friend_id=me AND PENDING）
     */
    List<FriendEntity> queryPendingReceived(String userId);

}
