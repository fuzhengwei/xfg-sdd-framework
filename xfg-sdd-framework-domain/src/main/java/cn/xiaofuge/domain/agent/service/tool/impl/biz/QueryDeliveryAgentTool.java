package cn.xiaofuge.domain.agent.service.tool.impl.biz;

import cn.xiaofuge.domain.agent.adapter.port.ITradeQueryPort;
import cn.xiaofuge.domain.agent.model.entity.DeliveryRecordViewEntity;
import cn.xiaofuge.domain.agent.service.tool.AbstractAgentTool;
import cn.xiaofuge.domain.agent.service.tool.ToolContext;
import cn.xiaofuge.domain.agent.service.tool.ToolInputSchema;
import cn.xiaofuge.domain.agent.service.tool.ToolSupport;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * query_delivery 工具：查订单发货记录（兑换码/权益凭证/物流单号，强制归属过滤）
 */
@Component("query_delivery")
public class QueryDeliveryAgentTool extends AbstractAgentTool {

    @Resource
    private ITradeQueryPort tradeQueryPort;

    @Override
    public String name() {
        return "query_delivery";
    }

    @Override
    public String description() {
        return "查询订单的发货记录（虚拟兑换码/权益凭证/物流单号及发货时间）。参数: orderNo(必填)。";
    }

    @Override
    public ToolInputSchema inputSchema() {
        return ToolInputSchema.builder()
                .property("orderNo", ToolInputSchema.TYPE_STRING, "订单号（必填）")
                .required("orderNo")
                .build();
    }

    @Override
    public String execute(String arguments, ToolContext context) {
        String userId = QueryOrderAgentTool.requireUserId(context);
        if (null == userId) {
            return "错误: 缺少登录用户身份，无法查询发货记录";
        }
        Map<String, Object> args = ToolSupport.parse(arguments);
        String orderNo = ToolSupport.stripQuotes(ToolSupport.text(args, "orderNo")).strip();
        if (orderNo.isEmpty()) {
            return "错误: orderNo 必填";
        }
        List<DeliveryRecordViewEntity> records = tradeQueryPort.queryDeliveryRecords(orderNo, userId);
        if (records.isEmpty()) {
            return "订单 " + orderNo + " 暂无发货记录（可能未支付或尚未发货）";
        }
        StringBuilder sb = new StringBuilder("订单 ").append(orderNo).append(" 发货记录:\n");
        for (DeliveryRecordViewEntity record : records) {
            sb.append("- 类型 ").append(record.getDeliveryType())
                    .append(" | 状态 ").append(record.getStatus())
                    .append(" | 内容 ").append(record.getDeliveryContent())
                    .append(" | 时间 ").append(ToolSupport.time(record.getDeliverTime())).append('\n');
        }
        return sb.toString();
    }

}
