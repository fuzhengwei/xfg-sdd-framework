package cn.xiaofuge.domain.trade.service.order.price.calculator;

import cn.xiaofuge.domain.trade.adapter.port.IMemberDiscountPort;
import cn.xiaofuge.domain.trade.service.order.price.PriceCalculateContext;
import cn.xiaofuge.domain.trade.service.order.price.PriceCalculator;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Component;

/**
 * 会员折扣计算器（ORDER = 20）
 * <p>
 * 会员身份经 IMemberDiscountPort 防腐层查询（当前基础设施统一无折扣）；
 * 后续 member 域沉淀后仅替换 Port 实现。
 */
@Component
public class MemberDiscountCalculator implements PriceCalculator {

    @Resource
    private IMemberDiscountPort memberDiscountPort;

    @Override
    public int order() {
        return ORDER_MEMBER_DISCOUNT;
    }

    @Override
    public void calculate(PriceCalculateContext context) {
        int rate = memberDiscountPort.discountRate(context.getUserId());
        if (rate >= 100) {
            return;
        }
        int discount = context.getPayPrice() - context.getPayPrice() * rate / 100;
        if (discount <= 0) {
            return;
        }
        context.setDiscountPrice(context.getDiscountPrice() + discount);
        context.setPayPrice(context.getPayPrice() - discount);
        context.setDiscountDetail(append(context.getDiscountDetail(), "会员折扣-" + discount + "分"));
    }

    private String append(String detail, String segment) {
        return detail == null ? segment : detail + "；" + segment;
    }

}
