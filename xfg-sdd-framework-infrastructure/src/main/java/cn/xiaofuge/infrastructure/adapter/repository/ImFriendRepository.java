package cn.xiaofuge.infrastructure.adapter.repository;

import cn.xiaofuge.domain.im.adapter.repository.IImFriendRepository;
import cn.xiaofuge.domain.im.model.entity.FriendEntity;
import cn.xiaofuge.domain.im.model.valobj.FriendStatusEnumVO;
import cn.xiaofuge.infrastructure.dao.IImFriendDao;
import cn.xiaofuge.infrastructure.dao.po.ImFriendPO;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * IM 好友关系仓储实现（实现 domain 接口，PO ↔ Entity 手写转换）
 */
@Repository
public class ImFriendRepository implements IImFriendRepository {

    @Resource
    private IImFriendDao imFriendDao;

    @Override
    public FriendEntity queryFriend(String userId, String friendId) {
        ImFriendPO friendPO = imFriendDao.queryFriend(ImFriendPO.builder()
                .userId(userId)
                .friendId(friendId)
                .build());
        return null == friendPO ? null : toEntity(friendPO);
    }

    @Override
    public void insertFriend(FriendEntity friend) {
        imFriendDao.insert(ImFriendPO.builder()
                .userId(friend.getUserId())
                .friendId(friend.getFriendId())
                .status(friend.getStatus().getCode())
                .applyNote(friend.getApplyNote())
                .remark(friend.getRemark())
                .build());
    }

    @Override
    public void updateStatus(String userId, String friendId, FriendStatusEnumVO status) {
        imFriendDao.updateStatus(ImFriendPO.builder()
                .userId(userId)
                .friendId(friendId)
                .status(status.getCode())
                .build());
    }

    @Override
    public void updateRemark(String userId, String friendId, String remark) {
        imFriendDao.updateRemark(ImFriendPO.builder()
                .userId(userId)
                .friendId(friendId)
                .remark(remark)
                .build());
    }

    @Override
    public List<FriendEntity> queryAcceptedByUser(String userId) {
        return imFriendDao.queryAcceptedByUser(userId).stream().map(this::toEntity).toList();
    }

    @Override
    public List<FriendEntity> queryAcceptedOfFriend(String userId) {
        return imFriendDao.queryAcceptedOfFriend(userId).stream().map(this::toEntity).toList();
    }

    @Override
    public List<FriendEntity> queryPendingReceived(String userId) {
        return imFriendDao.queryPendingReceived(userId).stream().map(this::toEntity).toList();
    }

    private FriendEntity toEntity(ImFriendPO po) {
        return FriendEntity.builder()
                .userId(po.getUserId())
                .friendId(po.getFriendId())
                .status(FriendStatusEnumVO.valueOfCode(po.getStatus()))
                .applyNote(po.getApplyNote())
                .remark(po.getRemark())
                .createTime(po.getCreateTime())
                .updateTime(po.getUpdateTime())
                .build();
    }

}
