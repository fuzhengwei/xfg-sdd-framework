package cn.xiaofuge.trigger.http;

import cn.xiaofuge.api.dto.ImFriendApplyRequestDTO;
import cn.xiaofuge.api.dto.ImFriendHandleRequestDTO;
import cn.xiaofuge.api.dto.ImFriendRemarkRequestDTO;
import cn.xiaofuge.api.dto.ImFriendResponseDTO;
import cn.xiaofuge.api.response.Response;
import cn.xiaofuge.domain.auth.adapter.repository.IUserRepository;
import cn.xiaofuge.domain.im.model.entity.FriendEntity;
import cn.xiaofuge.domain.im.service.IImFriendService;
import cn.xiaofuge.types.common.AuthContext;
import cn.xiaofuge.types.enums.ResponseCode;
import cn.xiaofuge.types.exception.AppException;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * IM 好友接口：申请 / 处理 / 好友列表 / 收到的申请
 */
@Slf4j
@RestController
@CrossOrigin("*")
@RequestMapping("/api/v1/im/friend")
public class ImFriendController {

    @Resource
    private IImFriendService imFriendService;
    @Resource
    private IUserRepository userRepository;

    /**
     * 发起好友申请
     * 调试：POST /api/v1/im/friend/apply
     */
    @PostMapping("/apply")
    public Response<Boolean> apply(@RequestBody ImFriendApplyRequestDTO requestDTO) {
        try {
            String userId = AuthContext.getUserId();
            if (StringUtils.isBlank(requestDTO.getFriendUserId())) {
                throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(), "目标用户不能为空");
            }
            imFriendService.apply(userId, requestDTO.getFriendUserId(), requestDTO.getApplyNote());
            return buildSuccess(true);
        } catch (Exception e) {
            return buildErrorResponse(e);
        }
    }

    /**
     * 处理收到的申请（同意 / 拒绝）
     * 调试：POST /api/v1/im/friend/handle
     */
    @PostMapping("/handle")
    public Response<Boolean> handle(@RequestBody ImFriendHandleRequestDTO requestDTO) {
        try {
            String userId = AuthContext.getUserId();
            if (StringUtils.isBlank(requestDTO.getApplicantUserId()) || null == requestDTO.getAccept()) {
                throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(), "参数不完整");
            }
            imFriendService.handle(userId, requestDTO.getApplicantUserId(), requestDTO.getAccept());
            return buildSuccess(true);
        } catch (Exception e) {
            return buildErrorResponse(e);
        }
    }

    /**
     * 我的好友列表
     * 调试：GET /api/v1/im/friend/list
     */
    @GetMapping("/list")
    public Response<List<ImFriendResponseDTO>> list() {
        try {
            String userId = AuthContext.getUserId();
            List<ImFriendResponseDTO> friends = imFriendService.listAccepted(userId).stream()
                    .map(entity -> toResponse(entity, "ACCEPTED"))
                    .toList();
            return buildSuccess(friends);
        } catch (Exception e) {
            return buildErrorResponse(e);
        }
    }

    /**
     * 发给我的待处理申请
     * 调试：GET /api/v1/im/friend/pending
     */
    @GetMapping("/pending")
    public Response<List<ImFriendResponseDTO>> pending() {
        try {
            String userId = AuthContext.getUserId();
            List<ImFriendResponseDTO> pendings = imFriendService.listPendingReceived(userId).stream()
                    .map(entity -> toResponse(entity, entity.getStatus().getCode()))
                    .toList();
            return buildSuccess(pendings);
        } catch (Exception e) {
            return buildErrorResponse(e);
        }
    }

    /**
     * 设置好友备注（存于设置人视角行）
     * 调试：POST /api/v1/im/friend/remark
     */
    @PostMapping("/remark")
    public Response<Boolean> remark(@RequestBody ImFriendRemarkRequestDTO requestDTO) {
        try {
            String userId = AuthContext.getUserId();
            if (StringUtils.isBlank(requestDTO.getFriendUserId())) {
                throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(), "好友用户不能为空");
            }
            imFriendService.setRemark(userId, requestDTO.getFriendUserId(), requestDTO.getRemark());
            return buildSuccess(true);
        } catch (Exception e) {
            return buildErrorResponse(e);
        }
    }

    /**
     * 统一转为"对方视角"DTO 并补充用户名/昵称（复用 auth 域用户仓储）
     */
    private ImFriendResponseDTO toResponse(FriendEntity entity, String status) {
        // 对方 = 与当前登录用户相对的一端（申请列表里 user_id 是申请人，好友列表里 friend_id 是对方）
        String peerId = AuthContext.getUserId().equals(entity.getUserId())
                ? entity.getFriendId()
                : entity.getUserId();
        var user = userRepository.queryByUserId(peerId);
        return ImFriendResponseDTO.builder()
                .friendUserId(peerId)
                .friendUsername(null == user ? null : user.getUsername())
                .friendNickname(null == user ? null : user.getNickname())
                .friendAvatar(null == user ? null : user.getAvatar())
                .friendRemark(entity.getRemark())
                .status(status)
                .applyNote(entity.getApplyNote())
                .build();
    }

    private <T> Response<T> buildSuccess(T data) {
        return Response.<T>builder()
                .code(ResponseCode.SUCCESS.getCode())
                .info(ResponseCode.SUCCESS.getInfo())
                .data(data)
                .build();
    }

    private <T> Response<T> buildErrorResponse(Exception e) {
        if (e instanceof AppException appException) {
            return Response.<T>builder()
                    .code(appException.getCode())
                    .info(appException.getInfo())
                    .build();
        }
        log.error("IM 好友接口未知异常", e);
        return Response.<T>builder()
                .code(ResponseCode.UN_ERROR.getCode())
                .info(ResponseCode.UN_ERROR.getInfo())
                .build();
    }

}
