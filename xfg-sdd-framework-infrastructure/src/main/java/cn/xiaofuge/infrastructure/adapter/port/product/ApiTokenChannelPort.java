package cn.xiaofuge.infrastructure.adapter.port.product;

import cn.xiaofuge.domain.product.adapter.port.IApiTokenChannelPort;
import cn.xiaofuge.domain.product.model.entity.ProductCommandEntity;
import cn.xiaofuge.infrastructure.gateway.apitoken.ApiTokenChannelGateway;
import cn.xiaofuge.types.enums.ResponseCode;
import cn.xiaofuge.types.exception.AppException;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * API Token 渠道预检端口实现（领域 port 只在 adapter/port 实现——同 repository 适配 dao）
 * <p>
 * 纯委托 ApiTokenChannelGateway 封装的外部售卖服务预检能力，不含业务逻辑；
 * 网关的 IllegalStateException 转译为领域异常（2005 渠道配置无效），阻断带病对接。
 */
@Slf4j
@Component
public class ApiTokenChannelPort implements IApiTokenChannelPort {

    @Resource
    private ApiTokenChannelGateway apiTokenChannelGateway;

    @Override
    public void verifyChannel(ProductCommandEntity.ChannelInfo channel) {
        try {
            apiTokenChannelGateway.verifyChannel(channel);
        } catch (IllegalStateException e) {
            throw new AppException(ResponseCode.PRODUCT_CHANNEL_INVALID.getCode(), e.getMessage());
        }
    }

}
