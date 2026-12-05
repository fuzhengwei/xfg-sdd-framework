package cn.xiaofuge.infrastructure.adapter.port.auth;

import cn.xiaofuge.domain.auth.adapter.port.IWechatPortalPort;
import cn.xiaofuge.infrastructure.gateway.wechat.WechatMpPortalGateway;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 微信公众号门户端口实现（领域 port 只在 adapter/port 实现——同 repository 适配 dao）
 * <p>
 * 纯委托 WechatMpPortalGateway 封装的公众号带参二维码/验签能力，不含业务逻辑；
 * 常驻装配（凭据未配置时调用报错，不影响启动）。
 */
@Slf4j
@Component
public class WechatPortalPort implements IWechatPortalPort {

    @Resource
    private WechatMpPortalGateway wechatMpPortalGateway;

    @Override
    public String createTempQrCode(String sceneStr, int expireSeconds) {
        return wechatMpPortalGateway.createTempQrCode(sceneStr, expireSeconds);
    }

    @Override
    public boolean verifySignature(String signature, String timestamp, String nonce) {
        return wechatMpPortalGateway.verifySignature(signature, timestamp, nonce);
    }
}
