package cn.xiaofuge.trigger.http;

import cn.xiaofuge.api.dto.ImBotRequestDTO;
import cn.xiaofuge.api.dto.ImWsTicketResponseDTO;
import cn.xiaofuge.api.dto.ImUserResponseDTO;
import cn.xiaofuge.api.response.Response;
import cn.xiaofuge.domain.auth.adapter.repository.IUserRepository;
import cn.xiaofuge.domain.im.adapter.port.IImAccessPort;
import cn.xiaofuge.domain.im.model.entity.AgentBindingEntity;
import cn.xiaofuge.domain.im.model.entity.BotRegisterResultEntity;
import cn.xiaofuge.domain.im.model.valobj.MemberTypeEnumVO;
import cn.xiaofuge.domain.im.model.valobj.TriggerPolicyEnumVO;
import cn.xiaofuge.domain.im.service.IImBotService;
import cn.xiaofuge.types.common.AuthContext;
import cn.xiaofuge.types.enums.ResponseCode;
import cn.xiaofuge.types.exception.AppException;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * IM 接入接口：WS 票据 / 用户搜索 / Bot 注册 / Agent 绑定 / 在线状态
 */
@Slf4j
@RestController
@CrossOrigin("*")
@RequestMapping("/api/v1/im")
public class ImAccessController {

    @Resource
    private IImAccessPort imAccessPort;
    @Resource
    private IImBotService imBotService;
    @Resource
    private IUserRepository userRepository;

    @Value("${im.netty.ws-path:/im/ws}")
    private String wsPath;

    @Value("${im.netty.port:8901}")
    private Integer wsPort;

    /**
     * 换取一次性 WS 握手票据（登录用户专用）
     * 调试：GET /api/v1/im/ws-ticket
     */
    @GetMapping("/ws-ticket")
    public Response<ImWsTicketResponseDTO> wsTicket() {
        try {
            String userId = AuthContext.getUserId();
            String ticket = imAccessPort.issueWsTicket(userId);
            return buildSuccess(ImWsTicketResponseDTO.builder()
                    .ticket(ticket)
                    .wsPath(wsPath)
                    .wsPort(wsPort)
                    .build());
        } catch (Exception e) {
            return buildErrorResponse(e);
        }
    }

    /**
     * 用户搜索（加好友入口）
     * 调试：GET /api/v1/im/user/search?keyword=xfg
     */
    @GetMapping("/user/search")
    public Response<List<ImUserResponseDTO>> searchUser(@RequestParam("keyword") String keyword) {
        try {
            if (StringUtils.isBlank(keyword)) {
                throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(), "搜索关键字不能为空");
            }
            List<ImUserResponseDTO> users = userRepository.searchByUsernameLike(keyword.trim(), 20).stream()
                    .map(user -> ImUserResponseDTO.builder()
                            .userId(user.getUserId())
                            .username(user.getUsername())
                            .nickname(user.getNickname())
                            .avatar(user.getAvatar())
                            .build())
                    .toList();
            return buildSuccess(users);
        } catch (Exception e) {
            return buildErrorResponse(e);
        }
    }

    /**
     * 注册 Bot（外部 harness 接入身份；Bot Token 明文仅本次返回）
     * 调试：POST /api/v1/im/bot/register
     */
    @PostMapping("/bot/register")
    public Response<ImBotRequestDTO.RegisterResponseDTO> registerBot(@RequestBody ImBotRequestDTO requestDTO) {
        try {
            String userId = AuthContext.getUserId();
            if (StringUtils.isBlank(requestDTO.getName())) {
                throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(), "Bot 名称不能为空");
            }
            BotRegisterResultEntity result = imBotService.register(userId, requestDTO.getName(), requestDTO.getEndpointDesc());
            return buildSuccess(ImBotRequestDTO.RegisterResponseDTO.builder()
                    .botId(result.getBotId())
                    .botToken(result.getBotToken())
                    .build());
        } catch (Exception e) {
            return buildErrorResponse(e);
        }
    }

    /**
     * 绑定 Bot 到会话（触发策略归平台配置）
     * 调试：PUT /api/v1/im/bot/bindings
     */
    @PutMapping("/bot/bindings")
    public Response<ImBotRequestDTO.BindingResponseDTO> bindBot(@RequestBody ImBotRequestDTO requestDTO) {
        try {
            String userId = AuthContext.getUserId();
            if (StringUtils.isBlank(requestDTO.getConversationId()) || StringUtils.isBlank(requestDTO.getBotId())) {
                throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(), "参数不完整");
            }
            TriggerPolicyEnumVO policy = TriggerPolicyEnumVO.valueOfCode(
                    StringUtils.defaultIfBlank(requestDTO.getTriggerPolicy(), "AT_MENTION"));
            imBotService.bind(requestDTO.getConversationId(), requestDTO.getBotId(), policy, userId);
            return buildSuccess(ImBotRequestDTO.BindingResponseDTO.builder()
                    .conversationId(requestDTO.getConversationId())
                    .botId(requestDTO.getBotId())
                    .triggerPolicy(policy.getCode())
                    .status("ACTIVE")
                    .build());
        } catch (Exception e) {
            return buildErrorResponse(e);
        }
    }

    /**
     * 会话绑定的 Agent 列表
     * 调试：GET /api/v1/im/bot/bindings?conversationId=conv_xxx
     */
    @GetMapping("/bot/bindings")
    public Response<List<ImBotRequestDTO.BindingResponseDTO>> listBindings(@RequestParam("conversationId") String conversationId) {
        try {
            List<ImBotRequestDTO.BindingResponseDTO> bindings = imBotService.bindingsOfConversation(conversationId).stream()
                    .map(binding -> ImBotRequestDTO.BindingResponseDTO.builder()
                            .conversationId(binding.getConversationId())
                            .botId(binding.getBotId())
                            .triggerPolicy(binding.getTriggerPolicy().getCode())
                            .status(binding.getStatus())
                            .build())
                    .toList();
            return buildSuccess(bindings);
        } catch (Exception e) {
            return buildErrorResponse(e);
        }
    }

    /**
     * Bot 自查绑定列表（X-Bot-Token 鉴权，Bot 专属）
     * harness 断线重连后据此恢复订阅面（conversationId + triggerPolicy）。
     * 调试：GET /api/v1/im/bot/my/bindings（Header: X-Bot-Token）
     */
    @GetMapping("/bot/my/bindings")
    public Response<List<ImBotRequestDTO.BindingResponseDTO>> myBindings() {
        try {
            String botId = AuthContext.getBotId();
            if (StringUtils.isBlank(botId)) {
                throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(), "需要 X-Bot-Token 鉴权");
            }
            List<ImBotRequestDTO.BindingResponseDTO> bindings = imBotService.bindingsOfBot(botId).stream()
                    .map(binding -> ImBotRequestDTO.BindingResponseDTO.builder()
                            .conversationId(binding.getConversationId())
                            .botId(binding.getBotId())
                            .triggerPolicy(binding.getTriggerPolicy().getCode())
                            .status(binding.getStatus())
                            .build())
                    .toList();
            return buildSuccess(bindings);
        } catch (Exception e) {
            return buildErrorResponse(e);
        }
    }

    /**
     * Bot 按 id 游标增量补拉触发事件（X-Bot-Token 鉴权，Bot 专属）
     * <p>
     * WS AGENT_TRIGGERED 仅加速，本接口是触发信号的持久兜底：
     * Agent 本地持久化 lastTriggerId，上线/重连后从此续拉（升序），
     * 再按 triggerSeq 走 GET /messages 组装上下文。
     * 调试：GET /api/v1/im/bot/my/triggers?fromId=0&limit=50（Header: X-Bot-Token）
     */
    @GetMapping("/bot/my/triggers")
    public Response<List<ImBotRequestDTO.TriggerEventResponseDTO>> myTriggers(
            @RequestParam(value = "fromId", defaultValue = "0") long fromId,
            @RequestParam(value = "limit", defaultValue = "50") int limit) {
        try {
            String botId = AuthContext.getBotId();
            if (StringUtils.isBlank(botId)) {
                throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(), "需要 X-Bot-Token 鉴权");
            }
            List<ImBotRequestDTO.TriggerEventResponseDTO> triggers = imBotService.triggersOfBot(botId, fromId, limit).stream()
                    .map(event -> ImBotRequestDTO.TriggerEventResponseDTO.builder()
                            .id(event.getId())
                            .conversationId(event.getConversationId())
                            .triggerSeq(event.getTriggerSeq())
                            .policy(event.getPolicy())
                            .createTime(event.getCreateTime())
                            .build())
                    .toList();
            return buildSuccess(triggers);
        } catch (Exception e) {
            return buildErrorResponse(e);
        }
    }

    /**
     * Bot 在线状态查询
     * 调试：GET /api/v1/im/bot/online?botId=bot_xxx
     */
    @GetMapping("/bot/online")
    public Response<ImBotRequestDTO.OnlineResponseDTO> botOnline(@RequestParam("botId") String botId) {
        try {
            return buildSuccess(ImBotRequestDTO.OnlineResponseDTO.builder()
                    .memberId(botId)
                    .memberType(MemberTypeEnumVO.BOT.getCode())
                    .online(imBotService.isOnline(botId))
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
        log.error("IM 接入接口未知异常", e);
        return Response.<T>builder()
                .code(ResponseCode.UN_ERROR.getCode())
                .info(ResponseCode.UN_ERROR.getInfo())
                .build();
    }

}
