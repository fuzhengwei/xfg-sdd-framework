package cn.xiaofuge.domain.trade.adapter.repository;

import cn.xiaofuge.domain.trade.model.entity.AddressEntity;

import java.util.List;

/**
 * 收货地址仓储（domain 定义，infrastructure 实现——同 repository 适配 dao）
 */
public interface IAddressRepository {

    /** 保存地址（新增或按归属更新）；isDefault=1 时清同用户其他默认 */
    AddressEntity save(AddressEntity address);

    /** 按地址编号 + 归属查询；不存在/不属于该用户返回 null */
    AddressEntity queryByAddressNoAndUser(String addressNo, String userId);

    /** 查询用户地址列表（默认地址优先，创建时间倒序） */
    List<AddressEntity> queryByUserId(String userId);

    /** 统计用户地址数量（防滥用上限校验） */
    int countByUserId(String userId);

    /** 删除地址（归属校验后物理删除） */
    int delete(String addressNo, String userId);

    /** 设为默认地址（先清同用户其他默认） */
    void markDefault(String addressNo, String userId);

}
