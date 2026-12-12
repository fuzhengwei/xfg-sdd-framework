package cn.xiaofuge.infrastructure.socket.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * IM socket 装配配置（业务线程池：Netty EventLoop 内禁止阻塞 IO，指令分发切换到此池）
 * <p>
 * 拒绝策略用 AbortPolicy：队列打满说明下游（DB/Redis）已过载，让 EventLoop 快速失败
 * 并向客户端回 SERVER_BUSY，绝不能 CallerRunsPolicy——那会把阻塞 IO 拖回 EventLoop，
 * 冻结同一 EventLoop 上所有连接的心跳与读写。
 */
@Configuration
public class ImSocketConfig {

    @Value("${im.netty.biz-threads:16}")
    private int bizThreads;

    @Bean("imBizExecutor")
    public ExecutorService imBizExecutor() {
        AtomicInteger seq = new AtomicInteger(1);
        ThreadFactory factory = runnable -> {
            Thread thread = new Thread(runnable, "im-biz-" + seq.getAndIncrement());
            thread.setDaemon(true);
            return thread;
        };
        return new ThreadPoolExecutor(bizThreads, bizThreads, 60L, TimeUnit.SECONDS,
                new LinkedBlockingQueue<>(10000), factory,
                new ThreadPoolExecutor.AbortPolicy());
    }

}
