package cn.xiaofuge.domain.agent.service.tool.impl.biz;

import cn.xiaofuge.domain.agent.adapter.port.ITradeQueryPort;
import cn.xiaofuge.domain.agent.model.entity.AgentCardEntity;
import cn.xiaofuge.domain.agent.model.entity.UserCouponViewEntity;
import cn.xiaofuge.domain.agent.service.tool.AbstractAgentTool;
import cn.xiaofuge.domain.agent.service.tool.ToolContext;
import cn.xiaofuge.domain.agent.service.tool.ToolInputSchema;
import cn.xiaofuge.domain.agent.service.tool.ToolSupport;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * query_my_coupons 工具：查我的优惠券（按状态过滤，强制归属过滤）
 */
@Component("query_my_coupons")
public class QueryMyCouponsAgentTool extends AbstractAgentTool {

    private static final int MAX_LIMIT = 10;
    private static final Set<String> VALID_STATUS = Set.of("UNUSED", "USED", "EXPIRED");

    @Resource
    private ITradeQueryPort tradeQueryPort;

    @Override
    public String name() {
        return "query_my_coupons";
    }

    @Override
    public String description() {
        return "查询用户本人的优惠券列表。参数: status(选填,UNUSED未使用/USED已使用/EXPIRED已过期,不填查全部)、limit(选填,默认5,上限10)。";
    }

    @Override
    public ToolInputSchema inputSchema() {
        return ToolInputSchema.builder()
                .property("status", ToolInputSchema.TYPE_STRING, "状态过滤：UNUSED/USED/EXPIRED，不填查全部")
                .property("limit", ToolInputSchema.TYPE_INTEGER, "条数，默认 5，上限 10")
                .build();
    }

    @Override
    public String execute(String arguments, ToolContext context) {
        String userId = QueryOrderAgentTool.requireUserId(context);
        if (null == userId) {
            return "错误: 缺少登录用户身份，无法查询优惠券";
        }
        Map<String, Object> args = ToolSupport.parse(arguments);
        String status = ToolSupport.stripQuotes(ToolSupport.text(args, "status")).strip().toUpperCase();
        if (!status.isEmpty() && !VALID_STATUS.contains(status)) {
            return "错误: status 仅支持 UNUSED/USED/EXPIRED";
        }
        int limit = Math.min(MAX_LIMIT, Math.max(1, ToolSupport.intArg(args, "limit", 5)));
        List<UserCouponViewEntity> coupons = tradeQueryPort.queryUserCoupons(userId, status, limit);
        if (coupons.isEmpty()) {
            return "没有符合条件的优惠券";
        }
        for (UserCouponViewEntity coupon : coupons) {
            context.emitCard(AgentCardEntity.myCoupon(
                    coupon.getCouponName(),
                    coupon.getDeductAmount(),
                    coupon.getMinSpend(),
                    coupon.getStatusDesc()));
        }
        StringBuilder sb = new StringBuilder("我的优惠券:\n");
        for (UserCouponViewEntity coupon : coupons) {
            sb.append("- ").append(coupon.getCouponName())
                    .append(" | 抵扣 ").append(ToolSupport.yuan(coupon.getDeductAmount()))
                    .append(" | 门槛 满 ").append(ToolSupport.yuan(coupon.getMinSpend()))
                    .append(" | ").append(coupon.getStatusDesc());
            if (null != coupon.getUsedOrderNo()) {
                sb.append(" | 用于 ").append(coupon.getUsedOrderNo());
            }
            sb.append('\n');
        }
        return ToolSupport.clip(sb.toString(), 3000);
    }

}
