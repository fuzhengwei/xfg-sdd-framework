package cn.xiaofuge.trigger.http;

import cn.xiaofuge.api.dto.ImConversationCreateRequestDTO;
import cn.xiaofuge.api.dto.ImConversationInviteRequestDTO;
import cn.xiaofuge.api.dto.ImConversationRenameRequestDTO;
import cn.xiaofuge.api.dto.ImConversationResponseDTO;
import cn.xiaofuge.api.dto.ImMessageResponseDTO;
import cn.xiaofuge.api.dto.ImUserResponseDTO;
import cn.xiaofuge.api.response.Response;
import cn.xiaofuge.domain.auth.adapter.repository.IUserRepository;
import cn.xiaofuge.domain.im.model.aggregate.ConversationAggregate;
import cn.xiaofuge.domain.im.model.entity.ConversationEntity;
import cn.xiaofuge.domain.im.model.entity.ConversationMemberEntity;
import cn.xiaofuge.domain.im.model.entity.MessageEntity;
import cn.xiaofuge.domain.im.model.valobj.ConversationTypeEnumVO;
import cn.xiaofuge.domain.im.model.valobj.MemberIdVO;
import cn.xiaofuge.domain.im.model.valobj.MemberTypeEnumVO;
import cn.xiaofuge.domain.im.service.IImConversationService;
import cn.xiaofuge.domain.im.service.IImMessageService;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Objects;

/**
 * IM 会话接口：建会话（单聊/群聊/Agent）/ 邀请成员（授权分享）/ 会话列表 / 成员 / 历史消息
 */
@Slf4j
@RestController
@CrossOrigin("*")
@RequestMapping("/api/v1/im/conversation")
public class ImConversationController {

    @Resource
    private IImConversationService imConversationService;
    @Resource
    private IImMessageService imMessageService;
    @Resource
    private IUserRepository userRepository;

    /**
     * 创建会话
     * 调试：POST /api/v1/im/conversation/create
     */
    @PostMapping("/create")
    public Response<ImConversationResponseDTO> create(@RequestBody ImConversationCreateRequestDTO requestDTO) {
        try {
            String userId = AuthContext.getUserId();
            String type = StringUtils.trimToEmpty(requestDTO.getType()).toUpperCase();
            ConversationEntity conversation = switch (type) {
                case "SINGLE" -> {
                    if (StringUtils.isBlank(requestDTO.getTargetUserId())) {
                        throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(), "单聊需指定目标用户");
                    }
                    yield imConversationService.createSingle(userId, requestDTO.getTargetUserId());
                }
                case "GROUP" -> {
                    if (StringUtils.isBlank(requestDTO.getName())) {
                        throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(), "群聊需指定名称");
                    }
                    yield imConversationService.createGroup(userId, requestDTO.getName(), requestDTO.getMemberUserIds());
                }
                case "AGENT" -> {
                    if (StringUtils.isBlank(requestDTO.getName())) {
                        throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(), "Agent 会话需指定名称");
                    }
                    yield imConversationService.createAgent(userId, requestDTO.getName());
                }
                default -> throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(), "未知会话类型: " + type);
            };
            return buildSuccess(toResponse(conversation, userId));
        } catch (Exception e) {
            return buildErrorResponse(e);
        }
    }

    /**
     * 邀请成员（会话发起人授权好友加入）
     * 调试：POST /api/v1/im/conversation/invite
     */
    @PostMapping("/invite")
    public Response<Boolean> invite(@RequestBody ImConversationInviteRequestDTO requestDTO) {
        try {
            String userId = AuthContext.getUserId();
            if (StringUtils.isBlank(requestDTO.getConversationId())
                    || null == requestDTO.getMemberUserIds() || requestDTO.getMemberUserIds().isEmpty()) {
                throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(), "参数不完整");
            }
            List<MemberIdVO> invitees = requestDTO.getMemberUserIds().stream()
                    .map(id -> MemberIdVO.builder().id(id).type(MemberTypeEnumVO.USER).build())
                    .toList();
            imConversationService.inviteMembers(requestDTO.getConversationId(), userId, invitees);
            return buildSuccess(true);
        } catch (Exception e) {
            return buildErrorResponse(e);
        }
    }

    /**
     * 修改群聊名称（群主/管理员）
     * 调试：POST /api/v1/im/conversation/rename
     */
    @PostMapping("/rename")
    public Response<ImConversationResponseDTO> rename(@RequestBody ImConversationRenameRequestDTO requestDTO) {
        try {
            String userId = AuthContext.getUserId();
            if (StringUtils.isBlank(requestDTO.getConversationId())) {
                throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(), "参数不完整");
            }
            ConversationEntity conversation = imConversationService.renameGroup(
                    requestDTO.getConversationId(), userId, requestDTO.getName());
            return buildSuccess(ImConversationResponseDTO.builder()
                    .conversationId(conversation.getConversationId())
                    .type(conversation.getType().getCode())
                    .name(conversation.getName())
                    .ownerId(conversation.getOwnerId())
                    .build());
        } catch (Exception e) {
            return buildErrorResponse(e);
        }
    }

    /**
     * 我参与的会话列表（含 lastSeq，供前端未读角标计算）
     * 调试：GET /api/v1/im/conversation/list
     */
    @GetMapping("/list")
    public Response<List<ImConversationResponseDTO>> list() {
        try {
            String userId = AuthContext.getUserId();
            List<ImConversationResponseDTO> conversations = imConversationService.listMine(userId).stream()
                    .map(conversation -> toResponse(conversation, userId))
                    .toList();
            return buildSuccess(conversations);
        } catch (Exception e) {
            return buildErrorResponse(e);
        }
    }

    /**
     * 会话成员列表
     * 调试：GET /api/v1/im/conversation/members?conversationId=conv_xxx
     */
    @GetMapping("/members")
    public Response<ImConversationResponseDTO.MemberListDTO> members(@RequestParam("conversationId") String conversationId) {
        try {
            String userId = AuthContext.getUserId();
            // 鉴权复用成员校验（不泄露会话存在性）
            imConversationService.requireMemberConversation(conversationId,
                    MemberIdVO.builder().id(userId).type(MemberTypeEnumVO.USER).build());
            List<ImConversationResponseDTO.MemberDTO> members = imConversationService.listMembers(conversationId).stream()
                    .map(this::toMemberDTO)
                    .toList();
            return buildSuccess(ImConversationResponseDTO.MemberListDTO.builder()
                    .conversationId(conversationId)
                    .members(members)
                    .build());
        } catch (Exception e) {
            return buildErrorResponse(e);
        }
    }

    /**
     * 历史消息：beforeSeq 向前翻页（降序返回）/ fromSeq 增量拉取（升序返回）
     * 身份双通道：人类 Bearer JWT / Bot X-Bot-Token（必须是会话成员）。
     * Bot 离线补拉约定：以本地已处理 seq 作为 fromSeq 增量续拉。
     * 调试：GET /api/v1/im/conversation/messages?conversationId=conv_xxx&beforeSeq=100&limit=30
     */
    @GetMapping("/messages")
    public Response<List<ImMessageResponseDTO>> messages(@RequestParam("conversationId") String conversationId,
                                                         @RequestParam(value = "beforeSeq", required = false) Long beforeSeq,
                                                         @RequestParam(value = "fromSeq", required = false) Long fromSeq,
                                                         @RequestParam(value = "limit", defaultValue = "30") int limit) {
        try {
            String botId = AuthContext.getBotId();
            boolean isBot = StringUtils.isNotBlank(botId);
            imConversationService.requireMemberConversation(conversationId,
                    MemberIdVO.builder()
                            .id(isBot ? botId : AuthContext.getUserId())
                            .type(isBot ? MemberTypeEnumVO.BOT : MemberTypeEnumVO.USER)
                            .build());
            int safeLimit = Math.min(Math.max(limit, 1), 100);
            List<MessageEntity> messages;
            if (null != fromSeq) {
                messages = imMessageService.queryAfter(conversationId, fromSeq, safeLimit);
            } else {
                long before = null == beforeSeq ? imMessageService.maxSeq(conversationId) + 1 : beforeSeq;
                messages = imMessageService.queryBefore(conversationId, before, safeLimit);
            }
            return buildSuccess(messages.stream().map(this::toMessageResponse).toList());
        } catch (Exception e) {
            return buildErrorResponse(e);
        }
    }

    private ImConversationResponseDTO toResponse(ConversationEntity conversation, String currentUserId) {
        ConversationAggregate aggregate = imConversationService.queryAggregate(conversation.getConversationId());
        int memberCount = null == aggregate || null == aggregate.getMembers() ? 0 : aggregate.getMembers().size();
        // 单聊补对方展示信息：排除当前登录用户（而非创建者）——同一单聊双方视角各自看到对方
        ImUserResponseDTO peerUser = null;
        if (Objects.equals(ConversationTypeEnumVO.SINGLE, conversation.getType()) && null != aggregate) {
            peerUser = aggregate.getMembers().stream()
                    .filter(member -> MemberTypeEnumVO.USER == member.getMemberType()
                            && !Objects.equals(member.getMemberId(), currentUserId))
                    .findFirst()
                    .map(member -> toUserDTO(member.getMemberId()))
                    .orElse(null);
        }
        // 会话列表摘要：取最后一条消息（发送者昵称 + 内容）
        ImConversationResponseDTO.LastMessageDTO lastMessage = null;
        MessageEntity latest = imMessageService.queryLatest(conversation.getConversationId());
        if (null != latest) {
            ImUserResponseDTO sender = toUserDTO(latest.getSenderId());
            lastMessage = ImConversationResponseDTO.LastMessageDTO.builder()
                    .senderName(null == sender ? latest.getSenderId() : sender.getNickname())
                    .msgType(null == latest.getMsgType() ? null : latest.getMsgType().getCode())
                    .content(latest.getContent())
                    .seq(latest.getSeq())
                    .createTime(null == latest.getCreateTime() ? null : latest.getCreateTime().getTime())
                    .build();
        }
        return ImConversationResponseDTO.builder()
                .conversationId(conversation.getConversationId())
                .type(conversation.getType().getCode())
                .name(conversation.getName())
                .ownerId(conversation.getOwnerId())
                .lastSeq(imMessageService.maxSeq(conversation.getConversationId()))
                .memberCount(memberCount)
                .peerUser(peerUser)
                .lastMessage(lastMessage)
                .build();
    }

    private ImConversationResponseDTO.MemberDTO toMemberDTO(ConversationMemberEntity member) {
        ImConversationResponseDTO.MemberDTO dto = new ImConversationResponseDTO.MemberDTO();
        dto.setMemberId(member.getMemberId());
        dto.setMemberType(member.getMemberType().getCode());
        dto.setRole(member.getRole().getCode());
        return dto;
    }

    private ImUserResponseDTO toUserDTO(String userId) {
        var user = userRepository.queryByUserId(userId);
        return ImUserResponseDTO.builder()
                .userId(userId)
                .username(null == user ? null : user.getUsername())
                .nickname(null == user ? null : user.getNickname())
                .avatar(null == user ? null : user.getAvatar())
                .build();
    }

    private ImMessageResponseDTO toMessageResponse(MessageEntity message) {
        return ImMessageResponseDTO.builder()
                .conversationId(message.getConversationId())
                .seq(message.getSeq())
                .senderId(message.getSenderId())
                .senderType(message.getSenderType().getCode())
                .msgType(message.getMsgType().getCode())
                .content(message.getContent())
                .replyToSeq(message.getReplyToSeq())
                .clientReqId(message.getClientReqId())
                .createTime(null == message.getCreateTime() ? null : message.getCreateTime().getTime())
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
        log.error("IM 会话接口未知异常", e);
        return Response.<T>builder()
                .code(ResponseCode.UN_ERROR.getCode())
                .info(ResponseCode.UN_ERROR.getInfo())
                .build();
    }

}
