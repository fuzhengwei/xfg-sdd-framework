package cn.xiaofuge.trigger.http;

import cn.xiaofuge.api.dto.ImMessageResponseDTO;
import cn.xiaofuge.api.dto.ImMessageSendRequestDTO;
import cn.xiaofuge.api.response.Response;
import cn.xiaofuge.cases.IImMessageCaseService;
import cn.xiaofuge.domain.im.model.entity.MessageCommandEntity;
import cn.xiaofuge.domain.im.model.entity.MessageEntity;
import cn.xiaofuge.domain.im.model.valobj.MemberTypeEnumVO;
import cn.xiaofuge.domain.im.model.valobj.MessageTypeEnumVO;
import cn.xiaofuge.types.common.AuthContext;
import cn.xiaofuge.types.enums.ResponseCode;
import cn.xiaofuge.types.exception.AppException;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * IM 消息接口（HTTP 兜底发送入口，与 WS MSG_SEND 走同一 case 编排）
 */
@Slf4j
@RestController
@CrossOrigin("*")
@RequestMapping("/api/v1/im/message")
public class ImMessageController {

    @Resource
    private IImMessageCaseService imMessageCaseService;

    /**
     * 发送消息（WS 不可用时的 HTTP 兜底；幂等键 clientReqId 可空）
     * 身份双通道：人类 Bearer JWT（userId）/ Bot X-Bot-Token（botId），
     * Bot 必须已是会话成员（绑定会话时自动入会）。
     * 调试：POST /api/v1/im/message/send
     */
    @PostMapping("/send")
    public Response<ImMessageResponseDTO> send(@RequestBody ImMessageSendRequestDTO requestDTO) {
        try {
            String botId = AuthContext.getBotId();
            boolean isBot = StringUtils.isNotBlank(botId);
            String senderId = isBot ? botId : AuthContext.getUserId();
            if (StringUtils.isBlank(requestDTO.getConversationId())) {
                throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(), "会话ID不能为空");
            }
            MessageCommandEntity command = MessageCommandEntity.builder()
                    .conversationId(requestDTO.getConversationId())
                    .senderId(senderId)
                    .senderType(isBot ? MemberTypeEnumVO.BOT : MemberTypeEnumVO.USER)
                    .msgType(MessageTypeEnumVO.valueOfCode(StringUtils.defaultIfBlank(requestDTO.getMsgType(), "TEXT")))
                    .content(requestDTO.getContent())
                    .replyToSeq(requestDTO.getReplyToSeq())
                    .clientReqId(requestDTO.getClientReqId())
                    .build();
            MessageEntity message = imMessageCaseService.send(command);
            return buildSuccess(ImMessageResponseDTO.builder()
                    .conversationId(message.getConversationId())
                    .seq(message.getSeq())
                    .senderId(message.getSenderId())
                    .senderType(message.getSenderType().getCode())
                    .msgType(message.getMsgType().getCode())
                    .content(message.getContent())
                    .replyToSeq(message.getReplyToSeq())
                    .clientReqId(message.getClientReqId())
                    .createTime(null == message.getCreateTime() ? null : message.getCreateTime().getTime())
                    .build());
        } catch (Exception e) {
            return buildErrorResponse(e);
        }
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
        log.error("IM 消息接口未知异常", e);
        return Response.<T>builder()
                .code(ResponseCode.UN_ERROR.getCode())
                .info(ResponseCode.UN_ERROR.getInfo())
                .build();
    }

}
