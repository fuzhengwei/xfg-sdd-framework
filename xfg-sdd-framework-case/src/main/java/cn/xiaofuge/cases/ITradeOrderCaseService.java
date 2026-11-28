package cn.xiaofuge.cases;

import cn.xiaofuge.domain.trade.model.valobj.OrderCreatedValObj;
import cn.xiaofuge.domain.trade.model.entity.CreateOrderCommandEntity;

/**
 * 交易下单用例服务接口
 */
public interface ITradeOrderCaseService {

    /**
     * 下单：商品校验 → 库存预扣 → 算价 → 落单 → 创建支付单
     */
    OrderCreatedValObj createOrder(CreateOrderCommandEntity command);

    /**
     * 取消待支付订单（状态断言 + 库存回补）
     */
    void cancelOrder(String orderNo, String userId);

}
