package cn.xiaofuge.infrastructure.adapter.repository;

import cn.xiaofuge.domain.payment.adapter.repository.IPayNotifyTaskRepository;
import cn.xiaofuge.domain.payment.model.entity.PayNotifyTaskEntity;
import cn.xiaofuge.domain.payment.model.valobj.PaymentNotifyTaskStatusEnumVO;
import cn.xiaofuge.infrastructure.dao.IPayNotifyTaskDao;
import cn.xiaofuge.infrastructure.dao.po.PayNotifyTaskPO;
import com.alibaba.fastjson.JSON;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 支付通知留痕与重试仓储实现（适配 pay_notify_task 表，不含业务逻辑）
 */
@Slf4j
@Repository
public class PayNotifyTaskRepository implements IPayNotifyTaskRepository {

    @Resource
    private IPayNotifyTaskDao payNotifyTaskDao;

    @Override
    public PayNotifyTaskEntity save(PayNotifyTaskEntity task) {
        PayNotifyTaskPO po = PayNotifyTaskPO.builder()
                .channelCode(task.getChannelCode())
                .payload(task.getPayload())
                .headers(task.getHeaders())
                .status(PaymentNotifyTaskStatusEnumVO.WAITING.getCode())
                .retryCount(0)
                .build();
        payNotifyTaskDao.insert(po);

        task.setId(po.getId());
        task.setStatus(PaymentNotifyTaskStatusEnumVO.WAITING);
        task.setRetryCount(0);
        return task;
    }

    @Override
    public void markSuccess(Long id) {
        payNotifyTaskDao.markSuccess(id);
    }

    @Override
    public void markFail(Long id, String errorMsg, int retryCount, int retryDelayMinutes, boolean abandon) {
        payNotifyTaskDao.markFail(id, errorMsg, retryCount, retryDelayMinutes, abandon);
    }

    @Override
    public List<PayNotifyTaskEntity> queryWaiting(int limit) {
        List<PayNotifyTaskPO> poList = payNotifyTaskDao.queryWaiting(limit);
        return poList.stream().map(this::toEntity).toList();
    }

    private PayNotifyTaskEntity toEntity(PayNotifyTaskPO po) {
        return PayNotifyTaskEntity.builder()
                .id(po.getId())
                .channelCode(po.getChannelCode())
                .payload(po.getPayload())
                .headers(po.getHeaders())
                .status(toStatus(po.getStatus()))
                .retryCount(po.getRetryCount())
                .nextRetryTime(po.getNextRetryTime())
                .errorMsg(po.getErrorMsg())
                .createTime(po.getCreateTime())
                .build();
    }

    private PaymentNotifyTaskStatusEnumVO toStatus(Integer code) {
        for (PaymentNotifyTaskStatusEnumVO status : PaymentNotifyTaskStatusEnumVO.values()) {
            if (status.getCode() == code) {
                return status;
            }
        }
        return PaymentNotifyTaskStatusEnumVO.WAITING;
    }

}
