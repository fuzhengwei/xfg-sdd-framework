package cn.xiaofuge.domain.auth.service.login.strategy;

import cn.xiaofuge.domain.auth.adapter.port.ISocialAuthPort;
import cn.xiaofuge.domain.auth.model.aggregate.UserAggregate;
import cn.xiaofuge.domain.auth.model.entity.LoginCommandEntity;
import cn.xiaofuge.types.enums.ResponseCode;
import cn.xiaofuge.types.exception.AppException;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;

/**
 * 社交登录策略抽象基类（模板方法二级收口）
 * <p>
 * 各社交平台（小程序/开放平台扫码/公众号网页授权）的公共流程：
 * 授权码 → ISocialAuthPort 换平台唯一标识 → 查绑定用户；未绑定抛出，
 * 由上层引导走注册/绑定流程。平台差异全部下沉到 infrastructure 防腐层网关，
 * 本层只按 platform() 路由。新增社交平台 = 一个子类（声明 platform 与 loginType），零流程改动。
 */
@Slf4j
public abstract class AbstractSocialLoginStrategy extends AbstractLoginStrategy {

    @Resource
    protected ISocialAuthPort socialAuthPort;

    @Override
    protected UserAggregate doVerify(LoginCommandEntity command) {
        // 1. 参数完备性
        if (StringUtils.isBlank(command.getSocialCode())) {
            throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(), "社交授权码为空");
        }

        // 2. 授权码换平台唯一标识（防腐层隔离 OAuth 细节）
        String openId = socialAuthPort.exchangeOpenId(platform(), command.getSocialCode());
        if (StringUtils.isBlank(openId)) {
            recordFail(command, null, "社交授权失败");
            throw new AppException(ResponseCode.AUTH_SOCIAL_AUTH_FAIL.getCode(), ResponseCode.AUTH_SOCIAL_AUTH_FAIL.getInfo());
        }

        // 3. 查绑定用户
        UserAggregate user = userRepository.queryBySocialOpenId(platform(), openId);
        if (user == null) {
            log.info("社交账号未绑定. platform={} openId={}", platform(), openId);
            throw new AppException(ResponseCode.AUTH_USER_NOT_EXIST.getCode(), "社交账号未绑定，请先注册或绑定");
        }

        recordSuccess(command, user);
        return user;
    }

    @Override
    protected String attemptKey(LoginCommandEntity command) {
        return StringUtils.defaultString(command.getSocialCode());
    }

    /**
     * 本策略对应的社交平台标识（与 LoginTypeEnumVO.code 同源）
     */
    protected abstract String platform();

}
