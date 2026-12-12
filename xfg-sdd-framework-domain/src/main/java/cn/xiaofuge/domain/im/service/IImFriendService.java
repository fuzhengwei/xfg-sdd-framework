package cn.xiaofuge.domain.im.service;

import cn.xiaofuge.domain.im.model.entity.FriendEntity;

import java.util.List;

/**
 * IM 好友领域服务接口
 */
public interface IImFriendService {

    /**
     * 发起好友申请（不可加自己；已有 PENDING/ACCEPTED 关系拒绝重复申请；
     * DELETED 关系复活为 PENDING）
     */
    void apply(String userId, String targetUserId, String applyNote);

    /**
     * 处理收到的申请（接收方操作：同意 / 拒绝）
     *
     * @param operatorUserId 接收方用户ID
     * @param applicantUserId 申请方用户ID
     * @param accept true 同意 / false 拒绝
     */
    void handle(String operatorUserId, String applicantUserId, boolean accept);

    /**
     * 我的好友列表（两个方向合并，统一返回 userId=me、friendId=对方）
     */
    List<FriendEntity> listAccepted(String userId);

    /**
     * 发给我的待处理申请
     */
    List<FriendEntity> listPendingReceived(String userId);

    /**
     * 设置好友备注（存于设置人视角行，双向关系归一化后仅对设置人生效）
     */
    void setRemark(String userId, String friendUserId, String remark);

}
