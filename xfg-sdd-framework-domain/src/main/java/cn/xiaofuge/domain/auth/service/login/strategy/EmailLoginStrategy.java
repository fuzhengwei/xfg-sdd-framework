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
 * 邮箱验证码登录策略
 * <p>
 * 依赖 Redis 验证码（AuthService.sendEmailCode 写入），邮箱需已注册
 * （注册时绑定或登录态下 /email/bind 绑定）。与 {@link SmsLoginStrategy} 同构。
 */
@Slf4j
@Component
public class EmailLoginStrategy extends AbstractLoginStrategy {

    @Override
    protected UserAggregate doVerify(LoginCommandEntity command) {
        // 1. 参数完备性
        if (StringUtils.isBlank(command.getEmail()) || StringUtils.isBlank(command.getEmailCode())) {
            throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(), "邮箱或验证码为空");
        }

        // 2. 验证码比对（一次性：校验后删除，防重放）
        String box = command.getEmail().trim();
        String cachedCode = authTokenRepository.queryEmailCode(box);
        if (StringUtils.isBlank(cachedCode) || !cachedCode.equals(command.getEmailCode().trim())) {
            recordFail(command, null, "邮箱验证码错误");
            throw new AppException(ResponseCode.AUTH_EMAIL_CODE_ERROR.getCode(), ResponseCode.AUTH_EMAIL_CODE_ERROR.getInfo());
        }
        authTokenRepository.removeEmailCode(box);

        // 3. 邮箱需已注册
        UserAggregate user = userRepository.queryByEmail(box);
        if (user == null) {
            throw new AppException(ResponseCode.AUTH_USER_NOT_EXIST.getCode(), "邮箱未注册，请先注册并绑定邮箱");
        }

        recordSuccess(command, user);
        return user;
    }

    @Override
    public LoginTypeEnumVO loginType() {
        return LoginTypeEnumVO.EMAIL_CODE;
    }

    @Override
    protected String attemptKey(LoginCommandEntity command) {
        return StringUtils.defaultString(command.getEmail());
    }

}
