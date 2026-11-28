package cn.xiaofuge.infrastructure.adapter.port.delivery;

import cn.xiaofuge.domain.trade.adapter.port.ICodePoolPort;
import cn.xiaofuge.infrastructure.dao.ITradeCodePoolDao;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 兑换码码池端口实现（预导入兑换码表原子出码）
 */
@Slf4j
@Component
public class CodePoolPort implements ICodePoolPort {

    @Resource
    private ITradeCodePoolDao codePoolDao;

    @Override
    public String takeCode(Long orderId) {
        // 条件更新原子占用：竞争失败影响行数 0，视为码池耗尽/竞争失败
        int affected = codePoolDao.takeCode(orderId);
        if (affected == 0) {
            return null;
        }
        return codePoolDao.queryCodeByOrderId(orderId);
    }

    @Override
    public void giveBack(String code) {
        codePoolDao.giveBack(code);
        log.info("兑换码归还成功. code={}", code);
    }

}
