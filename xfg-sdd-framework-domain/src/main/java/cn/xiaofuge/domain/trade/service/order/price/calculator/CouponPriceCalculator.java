package cn.xiaofuge.domain.trade.service.order.price.calculator;

import cn.xiaofuge.domain.trade.service.order.price.PriceCalculateContext;
import cn.xiaofuge.domain.trade.service.order.price.PriceCalculator;
import org.springframework.stereotype.Component;

/**
 * 优惠券计算器（ORDER = 30，预留空实现）
 * <p>
 * coupon 域沉淀后补充核销逻辑与分摊，责任链自动挂载（Spring List 注入），
 * 本期只保证排序位与接口契约稳定。
 */
@Component
public class CouponPriceCalculator implements PriceCalculator {

    @Override
    public int order() {
        return ORDER_COUPON;
    }

    @Override
    public void calculate(PriceCalculateContext context) {
        // 预留：券域沉淀后实现核销与优惠分摊
    }

}
