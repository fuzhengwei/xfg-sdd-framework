package cn.xiaofuge.infrastructure.adapter.repository;

import cn.xiaofuge.domain.trade.adapter.repository.IAddressRepository;
import cn.xiaofuge.domain.trade.model.entity.AddressEntity;
import cn.xiaofuge.infrastructure.dao.ITradeAddressDao;
import cn.xiaofuge.infrastructure.dao.po.TradeAddressPO;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 收货地址仓储实现（适配 ITradeAddressDao）
 * <p>
 * 默认地址互斥事务收口：markDefault = 清他项 + 置默认（DAO clearDefault + save/update 默认位）。
 */
@Slf4j
@Repository
public class TradeAddressRepository implements IAddressRepository {

    @Resource
    private ITradeAddressDao tradeAddressDao;

    @Override
    public AddressEntity save(AddressEntity address) {
        TradeAddressPO po = toPO(address);
        // addressNo 唯一索引兜底：存在即更新，否则新增
        TradeAddressPO exists = tradeAddressDao.queryByAddressNoAndUser(po.getAddressNo(), po.getUserId());
        if (exists == null) {
            tradeAddressDao.insert(po);
        } else {
            tradeAddressDao.updateByAddressNoAndUser(po);
        }
        // 默认地址互斥：新默认清他项
        if (po.getIsDefault() != null && po.getIsDefault() == 1) {
            tradeAddressDao.clearDefault(po.getUserId(), po.getAddressNo());
        }
        return toEntity(tradeAddressDao.queryByAddressNoAndUser(po.getAddressNo(), po.getUserId()));
    }

    @Override
    public AddressEntity queryByAddressNoAndUser(String addressNo, String userId) {
        return toEntity(tradeAddressDao.queryByAddressNoAndUser(addressNo, userId));
    }

    @Override
    public List<AddressEntity> queryByUserId(String userId) {
        return tradeAddressDao.queryByUserId(userId).stream().map(this::toEntity).toList();
    }

    @Override
    public List<AddressEntity> queryPageAll(int page, int size, String keyword, String userId) {
        return tradeAddressDao.queryPageAll((page - 1) * size, size, keyword, userId).stream()
                .map(this::toEntity).toList();
    }

    @Override
    public long countPageAll(String keyword, String userId) {
        return tradeAddressDao.countPageAll(keyword, userId);
    }

    @Override
    public int countByUserId(String userId) {
        return tradeAddressDao.countByUserId(userId);
    }

    @Override
    public int delete(String addressNo, String userId) {
        return tradeAddressDao.delete(addressNo, userId);
    }

    @Override
    public void markDefault(String addressNo, String userId) {
        tradeAddressDao.clearDefault(userId, addressNo);
        // 置默认经 update 单点刷新（地址存在性由领域服务前置校验）
        TradeAddressPO po = tradeAddressDao.queryByAddressNoAndUser(addressNo, userId);
        if (po != null) {
            po.setIsDefault(1);
            tradeAddressDao.updateByAddressNoAndUser(po);
        }
    }

    private TradeAddressPO toPO(AddressEntity address) {
        return TradeAddressPO.builder()
                .id(address.getId())
                .addressNo(address.getAddressNo())
                .userId(address.getUserId())
                .receiver(address.getReceiver())
                .phone(address.getPhone())
                .province(address.getProvince())
                .city(address.getCity())
                .region(address.getRegion())
                .detailAddress(address.getDetailAddress())
                .email(address.getEmail())
                .isDefault(address.getIsDefault() == null ? 0 : address.getIsDefault())
                .build();
    }

    private AddressEntity toEntity(TradeAddressPO po) {
        if (po == null) {
            return null;
        }
        return AddressEntity.builder()
                .id(po.getId())
                .addressNo(po.getAddressNo())
                .userId(po.getUserId())
                .receiver(po.getReceiver())
                .phone(po.getPhone())
                .province(po.getProvince())
                .city(po.getCity())
                .region(po.getRegion())
                .detailAddress(po.getDetailAddress())
                .email(po.getEmail())
                .isDefault(po.getIsDefault())
                .createTime(po.getCreateTime())
                .updateTime(po.getUpdateTime())
                .build();
    }

}
