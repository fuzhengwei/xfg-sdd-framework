package cn.xiaofuge.domain.im.service.friend;

import cn.xiaofuge.domain.im.adapter.port.IImPushPort;
import cn.xiaofuge.domain.im.adapter.repository.IImFriendRepository;
import cn.xiaofuge.domain.im.model.entity.FriendEntity;
import cn.xiaofuge.domain.im.model.entity.ImEventEntity;
import cn.xiaofuge.domain.im.model.valobj.FriendStatusEnumVO;
import cn.xiaofuge.domain.im.model.valobj.MemberIdVO;
import cn.xiaofuge.domain.im.model.valobj.MemberTypeEnumVO;
import cn.xiaofuge.domain.im.service.IImFriendService;
import cn.xiaofuge.types.enums.ResponseCode;
import cn.xiaofuge.types.exception.AppException;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * IM 好友领域服务实现
 */
@Slf4j
@Service
public class ImFriendService implements IImFriendService {

    @Resource
    private IImFriendRepository imFriendRepository;
    @Resource
    private IImPushPort imPushPort;

    @Override
    public void apply(String userId, String targetUserId, String applyNote) {
        if (Objects.equals(userId, targetUserId)) {
            throw new AppException(ResponseCode.IM_FRIEND_SELF.getCode(), ResponseCode.IM_FRIEND_SELF.getInfo());
        }
        // 双向去重：任一方向已有 PENDING / ACCEPTED 关系即拒绝重复申请
        FriendEntity forward = imFriendRepository.queryFriend(userId, targetUserId);
        FriendEntity reverse = imFriendRepository.queryFriend(targetUserId, userId);
        if ((null != forward && isBlocking(forward.getStatus()))
                || (null != reverse && isBlocking(reverse.getStatus()))) {
            throw new AppException(ResponseCode.IM_FRIEND_EXISTS.getCode(), ResponseCode.IM_FRIEND_EXISTS.getInfo());
        }
        if (null != forward && FriendStatusEnumVO.DELETED == forward.getStatus()) {
            // 删除过的好友复活申请，避免唯一键冲突
            imFriendRepository.updateStatus(userId, targetUserId, FriendStatusEnumVO.PENDING);
            notifyFriendRequest(targetUserId, userId, applyNote);
            log.info("好友申请复活. userId={} targetUserId={}", userId, targetUserId);
            return;
        }
        imFriendRepository.insertFriend(FriendEntity.builder()
                .userId(userId)
                .friendId(targetUserId)
                .status(FriendStatusEnumVO.PENDING)
                .applyNote(applyNote)
                .build());
        notifyFriendRequest(targetUserId, userId, applyNote);
        log.info("好友申请已提交. userId={} targetUserId={}", userId, targetUserId);
    }

    @Override
    public void handle(String operatorUserId, String applicantUserId, boolean accept) {
        FriendEntity relation = imFriendRepository.queryFriend(applicantUserId, operatorUserId);
        if (null == relation || FriendStatusEnumVO.PENDING != relation.getStatus()) {
            throw new AppException(ResponseCode.IM_FRIEND_NOT_EXIST.getCode(), ResponseCode.IM_FRIEND_NOT_EXIST.getInfo());
        }
        imFriendRepository.updateStatus(applicantUserId, operatorUserId,
                accept ? FriendStatusEnumVO.ACCEPTED : FriendStatusEnumVO.REJECTED);
        // 实时通知申请人处理结果（离线静默，登录后靠列表兜底）
        imPushPort.push(MemberIdVO.builder().id(applicantUserId).type(MemberTypeEnumVO.USER).build(),
                ImEventEntity.of("FRIEND_REQUEST_RESULT", Map.of(
                        "operatorUserId", String.valueOf(operatorUserId),
                        "accept", accept)));
        log.info("好友申请已处理. applicant={} operator={} accept={}", applicantUserId, operatorUserId, accept);
    }

    @Override
    public List<FriendEntity> listAccepted(String userId) {
        // LinkedHashSet 按好友维度去重：双向关系（我加的 + 加我的）同时 ACCEPTED 时不重复返回
        Map<String, FriendEntity> dedup = new LinkedHashMap<>();
        // 我添加的好友（备注存于我的视角行，随行返回）
        for (FriendEntity entity : imFriendRepository.queryAcceptedByUser(userId)) {
            dedup.putIfAbsent(entity.getFriendId(), FriendEntity.builder()
                    .userId(userId)
                    .friendId(entity.getFriendId())
                    .status(FriendStatusEnumVO.ACCEPTED)
                    .remark(entity.getRemark())
                    .build());
        }
        // 添加我的好友（反向行归一化为同向表达；反向行 remark 属于对方视角，不携带）
        for (FriendEntity entity : imFriendRepository.queryAcceptedOfFriend(userId)) {
            dedup.putIfAbsent(entity.getUserId(), FriendEntity.builder()
                    .userId(userId)
                    .friendId(entity.getUserId())
                    .status(FriendStatusEnumVO.ACCEPTED)
                    .build());
        }
        return new ArrayList<>(dedup.values());
    }

    @Override
    public void setRemark(String userId, String friendUserId, String remark) {
        if (Objects.equals(userId, friendUserId)) {
            throw new AppException(ResponseCode.IM_FRIEND_SELF.getCode(), ResponseCode.IM_FRIEND_SELF.getInfo());
        }
        String safe = null == remark ? null : remark.trim();
        if (null != safe && safe.length() > 32) {
            throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(), "好友备注不能超过 32 字");
        }
        // 双向关系校验：任一方向 ACCEPTED 才允许设置备注
        FriendEntity forward = imFriendRepository.queryFriend(userId, friendUserId);
        FriendEntity reverse = imFriendRepository.queryFriend(friendUserId, userId);
        boolean accepted = (null != forward && FriendStatusEnumVO.ACCEPTED == forward.getStatus())
                || (null != reverse && FriendStatusEnumVO.ACCEPTED == reverse.getStatus());
        if (!accepted) {
            throw new AppException(ResponseCode.IM_FRIEND_NOT_EXIST.getCode(), ResponseCode.IM_FRIEND_NOT_EXIST.getInfo());
        }
        if (null != forward) {
            imFriendRepository.updateRemark(userId, friendUserId, safe);
            return;
        }
        // 我是被申请方：无我的视角行，补一行同向 ACCEPTED 记录承载备注（uk 按方向不冲突）
        imFriendRepository.insertFriend(FriendEntity.builder()
                .userId(userId)
                .friendId(friendUserId)
                .status(FriendStatusEnumVO.ACCEPTED)
                .remark(safe)
                .build());
        log.info("好友备注落库（补同向行）. userId={} friendUserId={}", userId, friendUserId);
    }

    @Override
    public List<FriendEntity> listPendingReceived(String userId) {
        return imFriendRepository.queryPendingReceived(userId);
    }

    private boolean isBlocking(FriendStatusEnumVO status) {
        return FriendStatusEnumVO.PENDING == status || FriendStatusEnumVO.ACCEPTED == status;
    }

    /** 好友申请实时通知被加人（离线静默，登录后靠 pending 列表兜底） */
    private void notifyFriendRequest(String targetUserId, String applicantUserId, String applyNote) {
        imPushPort.push(MemberIdVO.builder().id(targetUserId).type(MemberTypeEnumVO.USER).build(),
                ImEventEntity.of("FRIEND_REQUEST", Map.of(
                        "applicantUserId", String.valueOf(applicantUserId),
                        "applyNote", null == applyNote ? "" : applyNote)));
    }

}
