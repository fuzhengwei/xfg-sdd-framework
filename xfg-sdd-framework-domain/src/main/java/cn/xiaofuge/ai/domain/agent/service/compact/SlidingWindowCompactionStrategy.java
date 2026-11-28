package cn.xiaofuge.ai.domain.agent.service.compact;

import cn.xiaofuge.ai.domain.agent.model.entity.MessageEntity;
import cn.xiaofuge.ai.domain.agent.model.entity.ModelConfigEntity;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 滑动窗口压缩策略：保留最近 N 条历史
 */
@Service("sliding")
public class SlidingWindowCompactionStrategy implements ICompactionStrategy {

    @Value("${agent.compact.window-size:16}")
    private int windowSize;

    @Override
    public List<MessageEntity> compact(List<MessageEntity> history, ModelConfigEntity modelConfig) {
        int size = history.size();
        if (size <= windowSize) {
            return history;
        }
        return history.subList(size - windowSize, size);
    }

}
