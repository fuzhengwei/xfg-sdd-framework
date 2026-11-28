package cn.xiaofuge.cases;

import cn.xiaofuge.domain.trade.model.entity.DeliveryCommandEntity;
import cn.xiaofuge.domain.trade.model.entity.DeliveryRecordEntity;

/**
 * 发货用例服务接口（回调树末端触发 / 管理侧手动补发共用）
 */
public interface IDeliveryCaseService {

    /**
     * 发货：装载订单 → 策略路由执行 → 记录落库 + 订单流转
     */
    DeliveryRecordEntity deliver(DeliveryCommandEntity command);

}
