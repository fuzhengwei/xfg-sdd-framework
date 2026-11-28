package cn.xiaofuge.infrastructure.adapter.port.delivery;

import cn.xiaofuge.domain.trade.adapter.port.IChannelApiDeliveryPort;
import cn.xiaofuge.infrastructure.dao.IProductChannelDao;
import cn.xiaofuge.infrastructure.dao.po.ProductChannelPO;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

/**
 * API 渠道交付端口实现（外部 HTTP 能力封装，不含业务逻辑）
 * <p>
 * 按 skuId 查 product_channel 渠道配置（url/app_id/app_token），
 * JDK HttpClient POST 订单信息到渠道交付 API（凭据走 X-App-Id/X-App-Token 头），
 * 约定响应 JSON：{code: "0000", data: "交付产物内容"}，非 0000 视为交付失败。
 */
@Slf4j
@Component
public class ChannelApiDeliveryPort implements IChannelApiDeliveryPort {

    private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    @Resource
    private IProductChannelDao productChannelDao;

    @Override
    public String deliver(Long skuId, String orderNo, String userId) {
        ProductChannelPO channel = productChannelDao.queryBySkuId(skuId);
        if (channel == null) {
            log.error("API 渠道配置不存在或已停用. skuId={}", skuId);
            throw new IllegalStateException("SKU 未配置 API 交付渠道: " + skuId);
        }

        try {
            Map<String, String> body = new HashMap<>();
            body.put("orderNo", orderNo);
            body.put("userId", userId);
            body.put("skuId", String.valueOf(skuId));

            HttpRequest.Builder requestBuilder = HttpRequest.newBuilder()
                    .uri(URI.create(channel.getApiUrl()))
                    .timeout(Duration.ofSeconds(10))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(JSON.toJSONString(body), StandardCharsets.UTF_8));
            if (channel.getAppId() != null && !channel.getAppId().isBlank()) {
                requestBuilder.header("X-App-Id", channel.getAppId());
            }
            if (channel.getAppToken() != null && !channel.getAppToken().isBlank()) {
                requestBuilder.header("X-App-Token", channel.getAppToken());
            }

            HttpResponse<String> response = HTTP_CLIENT.send(requestBuilder.build(), HttpResponse.BodyHandlers.ofString());
            log.info("API 渠道响应. skuId={} orderNo={} channel={} status={} bodyLen={}",
                    skuId, orderNo, channel.getChannelName(), response.statusCode(),
                    response.body() == null ? 0 : response.body().length());

            if (response.statusCode() != 200) {
                throw new IllegalStateException("渠道 API HTTP " + response.statusCode());
            }

            JSONObject result = JSON.parseObject(response.body());
            if (result == null || !"0000".equals(result.getString("code"))) {
                throw new IllegalStateException("渠道 API 返回失败: " + (result == null ? "空" : result.getString("info")));
            }
            return result.getString("data");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("渠道 API 调用中断", e);
        } catch (java.io.IOException e) {
            throw new IllegalStateException("渠道 API 调用异常: " + e.getMessage(), e);
        }
    }

}
