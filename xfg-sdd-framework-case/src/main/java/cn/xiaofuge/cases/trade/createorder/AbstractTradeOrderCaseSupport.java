package cn.xiaofuge.cases.trade.createorder;

import cn.bugstack.wrench.design.framework.tree.AbstractMultiThreadStrategyRouter;
import cn.xiaofuge.domain.trade.model.valobj.OrderCreatedValObj;
import cn.xiaofuge.cases.trade.createorder.factory.DefaultTradeOrderCaseFactory;
import cn.xiaofuge.domain.payment.service.IPaymentService;
import cn.xiaofuge.domain.product.service.IProductService;
import cn.xiaofuge.domain.trade.model.entity.CreateOrderCommandEntity;
import cn.xiaofuge.domain.trade.service.IOrderService;
import jakarta.annotation.Resource;

/**
 * 交易下单用例节点抽象骨架（wrench 策略树编排）
 * <p>
 * 统一持有跨域编排所需领域服务（product 校验 / trade 落单 / payment 收银），
 * 节点只做搬运与顺序编排，业务规则全部沉淀在领域层。
 */
public abstract class AbstractTradeOrderCaseSupport extends
        AbstractMultiThreadStrategyRouter<CreateOrderCommandEntity, DefaultTradeOrderCaseFactory.DynamicContext, OrderCreatedValObj> {

    /** 商品领域服务（上架/SKU 校验，product 域） */
    @Resource
    protected IProductService productService;

    /** 订单领域服务（价格责任链/落单/状态机，trade 域） */
    @Resource
    protected IOrderService orderService;

    /** 支付领域服务（创建支付单/预支付，payment 域） */
    @Resource
    protected IPaymentService paymentService;

    @Override
    protected void multiThread(CreateOrderCommandEntity requestParameter,
                               DefaultTradeOrderCaseFactory.DynamicContext dynamicContext) {
        // 本用例为串行编排，无并行分支
    }

}
