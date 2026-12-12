package cn.xiaofuge.infrastructure.dao;

import cn.xiaofuge.infrastructure.dao.po.ImBotPO;
import org.apache.ibatis.annotations.Mapper;

/**
 * IM Bot DAO
 */
@Mapper
public interface IImBotDao {

    /** 注册 Bot */
    void insert(ImBotPO botPO);

    /** 按 Bot 标识查询 */
    ImBotPO queryByBotId(String botId);

    /** 按 Token 哈希查询 */
    ImBotPO queryByTokenHash(String tokenHash);

}
