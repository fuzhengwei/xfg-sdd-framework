package cn.xiaofuge.domain.auth.service.login.strategy;

import cn.xiaofuge.domain.auth.model.aggregate.UserAggregate;
import cn.xiaofuge.domain.auth.model.entity.LoginCommandEntity;
import cn.xiaofuge.domain.auth.model.valobj.LoginTypeEnumVO;
import cn.xiaofuge.types.enums.ResponseCode;
import cn.xiaofuge.types.exception.AppException;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;

/**
 * 开放平台票据登录策略
 * <p>
 * 外部应用（如 dsh-java 项目空间）持应用凭证经开放接口预置成员并换发一次性登录票据，
 * 前端凭票据以 loginType=ticket 调统一登录接口换取令牌；票据读取即删除（防重放）。
 * 与 qrcode 同为"票据 → userId → 令牌"模型，票据由开放接口直写 userId（无 WAITING 态）。
 */
@Slf4j
@Component
public class TicketLoginStrategy extends AbstractLoginStrategy {

    @Override
    protected UserAggregate doVerify(LoginCommandEntity command) {
        // 1. 参数完备性
        if (StringUtils.isBlank(command.getTicket())) {
            throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(), "登录票据为空");
        }

        // 2. 一次性消费票据（读取即删除：过期/已消费/伪造统一拒绝）
        String userId = authTokenRepository.consumeLoginTicket(command.getTicket());
        if (StringUtils.isBlank(userId)) {
            recordFail(command, null, "登录票据无效或已过期");
            throw new AppException(ResponseCode.AUTH_TOKEN_INVALID.getCode(), "登录票据无效或已过期");
        }

        // 3. 装载票据绑定用户
        UserAggregate user = userRepository.queryByUserId(userId);
        if (user == null) {
            recordFail(command, userId, "票据用户不存在");
            throw new AppException(ResponseCode.AUTH_USER_NOT_EXIST.getCode(), ResponseCode.AUTH_USER_NOT_EXIST.getInfo());
        }

        recordSuccess(command, user);
        return user;
    }

    @Override
    public LoginTypeEnumVO loginType() {
        return LoginTypeEnumVO.TICKET;
    }

    @Override
    protected String attemptKey(LoginCommandEntity command) {
        return StringUtils.defaultString(command.getTicket());
    }

}
