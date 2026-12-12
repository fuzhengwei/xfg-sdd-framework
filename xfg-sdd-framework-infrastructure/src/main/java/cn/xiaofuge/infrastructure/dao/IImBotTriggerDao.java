package cn.xiaofuge.infrastructure.dao;

import cn.xiaofuge.infrastructure.dao.po.ImBotTriggerPO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * IM Agent 触发事件 DAO（im_bot_trigger）
 */
@Mapper
public interface IImBotTriggerDao {

    /** 幂等追加触发事件（uk 冲突静默忽略） */
    int insertIgnore(ImBotTriggerPO triggerPO);

    /** 按 id 游标增量拉取（升序，id &gt; fromId） */
    List<ImBotTriggerPO> queryByBot(@Param("botId") String botId,
                                    @Param("fromId") long fromId,
                                    @Param("limit") int limit);

}
