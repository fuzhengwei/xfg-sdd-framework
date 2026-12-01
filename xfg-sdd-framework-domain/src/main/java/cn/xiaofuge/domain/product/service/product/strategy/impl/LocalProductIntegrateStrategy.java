package cn.xiaofuge.domain.product.service.product.strategy.impl;

import cn.xiaofuge.domain.product.model.entity.ProductCommandEntity;
import cn.xiaofuge.domain.product.model.valobj.ProductSourceEnumVO;
import cn.xiaofuge.domain.product.service.product.strategy.AbstractProductIntegrateStrategy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 本地库配置商品对接策略（管理侧直建，联调常驻）
 * <p>
 * 标准信息直接落库（现有 createProduct 流程迁入）：只消费商品名/描述/SKU 定价库存，
 * 扩展信息与渠道坐标不填不校验（本地商品的发货由 virtual_code/virtual_rights/express 承接）；
 * outNo 可空，空则不做幂等复用（管理侧可建同名商品）。
 */
@Slf4j
@Component
public class LocalProductIntegrateStrategy extends AbstractProductIntegrateStrategy {

    @Override
    public ProductSourceEnumVO source() {
        return ProductSourceEnumVO.LOCAL;
    }

    @Override
    protected ProductCommandEntity wrap(ProductCommandEntity command) {
        assertStandardInfo(command);
        command.setSourceType(ProductSourceEnumVO.LOCAL.getCode());
        return command;
    }

}
