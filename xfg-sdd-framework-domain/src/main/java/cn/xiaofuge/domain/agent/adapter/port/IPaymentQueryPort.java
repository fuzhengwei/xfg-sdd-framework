package cn.xiaofuge.domain.agent.adapter.port;

import cn.xiaofuge.domain.agent.model.entity.PaymentViewEntity;

/**
 * 支付查询 Port（agent 域客服工具 → payment 域能力）
 * <p>
 * 领域间零依赖：跨域查询经本 port 收口，由 infrastructure/adapter/port 实现。
 * 调用方需先经订单归属校验取得 merchantOrderId，再查支付单。
 */
public interface IPaymentQueryPort {

    /**
     * 按商户单号查支付单；不存在返回 null
     */
    PaymentViewEntity queryByMerchantOrderId(String merchantOrderId);

}
