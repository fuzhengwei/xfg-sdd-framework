package cn.xiaofuge.domain.trade.adapter.port;

/**
 * 会员权益开通防腐层端口（domain 定义，infrastructure 实现）
 * <p>
 * 跨聚合操作（如延长登录域用户会员时长）收口在本 Port，
 * 未来对接 member 域时仅替换基础设施实现，领域与策略零改动。
 */
public interface IMemberRightsPort {

    /**
     * 为用户开通权益
     *
     * @return 权益凭证描述（写入发货记录，供用户查询追溯）
     */
    String grantRights(String userId, Long orderId, int days);

}
