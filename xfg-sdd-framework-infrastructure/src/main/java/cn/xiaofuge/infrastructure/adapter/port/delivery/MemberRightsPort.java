package cn.xiaofuge.infrastructure.adapter.port.delivery;

import cn.xiaofuge.domain.trade.adapter.port.IMemberRightsPort;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Random;

/**
 * 会员权益开通端口实现（当前为模拟开通）
 * <p>
 * member 域沉淀后替换为真实权益写入实现，trade 域发货策略零改动。
 */
@Slf4j
@Component
public class MemberRightsPort implements IMemberRightsPort {

    @Override
    public String grantRights(String userId, Long orderId, int days) {
        String credential = "RIGHTS-" + new SimpleDateFormat("yyyyMMddHHmmss").format(new Date())
                + "-" + String.format("%06d", new Random().nextInt(1_000_000));
        log.info("[Mock 权益] 开通完成. userId={} orderId={} days={} credential={}",
                userId, orderId, days, credential);
        return credential;
    }

}
