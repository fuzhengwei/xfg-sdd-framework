package cn.xiaofuge.infrastructure.gateway.payment.wechat;

import cn.xiaofuge.domain.payment.model.aggregate.PaymentOrderAggregate;
import cn.xiaofuge.domain.payment.model.entity.NotifyResultEntity;
import com.wechat.pay.java.core.RSAAutoCertificateConfig;
import com.wechat.pay.java.core.notification.NotificationParser;
import com.wechat.pay.java.core.notification.RequestParam;
import com.wechat.pay.java.service.payments.model.Transaction;
import com.wechat.pay.java.service.payments.nativepay.model.Amount;
import com.wechat.pay.java.service.payments.nativepay.model.PrepayRequest;
import com.wechat.pay.java.service.payments.nativepay.model.PrepayResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * 微信支付渠道网关（官方 SDK V3 真实实现）
 * <p>
 * 对接微信支付 V3：Native 扫码下单（/v3/pay/transactions/native，返回 code_url）
 * 与异步通知验签（平台证书）+ AES-256-GCM 解密 resource。
 * 激活条件 trade.pay.channel=wechat（渠道策略控制，未激活不装配）；
 * 凭据经环境变量注入（config/payment.yml 占位符）。
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "trade.pay.channel", havingValue = "wechat")
public class WechatPayChannelGateway {

    @Value("${trade.pay.wechat.mch-id}")
    private String mchId;

    /** 商户 API 证书序列号 */
    @Value("${trade.pay.wechat.mch-serial-no}")
    private String mchSerialNo;

    /** 商户 API 私钥（apiclient_key.pem 内容，环境变量注入，换行可用 \n 转义） */
    @Value("${trade.pay.wechat.private-key}")
    private String privateKey;

    /** APIv3 密钥（回调 resource 解密用） */
    @Value("${trade.pay.wechat.api-v3-key}")
    private String apiV3Key;

    /** 应用 AppID（公众号/小程序/开放平台，与下单商户号绑定） */
    @Value("${trade.pay.wechat.app-id}")
    private String appId;

    /** 异步通知地址（必须外网可达，否则收不到回调） */
    @Value("${trade.pay.wechat.notify-url:}")
    private String notifyUrl;

    /** SDK 配置（含平台证书自动更新，进程内复用） */
    private volatile RSAAutoCertificateConfig config;

    /**
     * 预支付下单：Native 下单返回 code_url（prepayInfo 即二维码内容，前端生成收款码）
     */
    public String prepay(PaymentOrderAggregate paymentOrder) {
        PrepayRequest prepayRequest = new PrepayRequest();
        prepayRequest.setAppid(appId);
        prepayRequest.setMchid(mchId);
        prepayRequest.setDescription("订单支付-" + paymentOrder.getMerchantOrderId());
        prepayRequest.setOutTradeNo(paymentOrder.getMerchantOrderId());
        prepayRequest.setNotifyUrl(notifyUrl);

        Amount amount = new Amount();
        amount.setTotal(paymentOrder.getAmount());
        prepayRequest.setAmount(amount);

        PrepayResponse response = nativePayService().prepay(prepayRequest);
        log.info("[微信支付] Native 预支付成功. merchantOrderId={} codeUrlLen={}",
                paymentOrder.getMerchantOrderId(), response.getCodeUrl().length());
        return response.getCodeUrl();
    }

    /**
     * 异步通知验签与解析：平台证书验签（Wechatpay-Signature/Serial/Timestamp/Nonce 头）
     * + AES-256-GCM 解密 resource → Transaction（out_trade_no/transaction_id/trade_state）
     */
    public NotifyResultEntity parseNotify(String payload, java.util.Map<String, String> headers) {
        if (headers == null
                || isBlank(headers.get("Wechatpay-Timestamp"))
                || isBlank(headers.get("Wechatpay-Nonce"))
                || isBlank(headers.get("Wechatpay-Signature"))
                || isBlank(headers.get("Wechatpay-Serial"))) {
            log.error("[微信支付] 回调缺少验签必需头. hasHeaders={}", headers != null);
            throw new IllegalStateException("微信支付回调缺少 Wechatpay-* 验签头");
        }

        RequestParam requestParam = new RequestParam.Builder()
                .serialNumber(headers.get("Wechatpay-Serial"))
                .nonce(headers.get("Wechatpay-Nonce"))
                .signature(headers.get("Wechatpay-Signature"))
                .timestamp(headers.get("Wechatpay-Timestamp"))
                .body(payload)
                .build();

        // 验签失败/解密失败抛 ServiceException 或 IllegalArgumentException，由 Trigger 收口拒绝
        Transaction transaction = notificationParser().parse(requestParam, Transaction.class);

        String outTradeNo = transaction.getOutTradeNo();
        String transactionId = transaction.getTransactionId();
        boolean success = transaction.getTradeState() == Transaction.TradeStateEnum.SUCCESS;
        log.info("[微信支付] 回调验签解密通过. outTradeNo={} transactionId={} tradeState={}",
                outTradeNo, transactionId, transaction.getTradeState());

        return NotifyResultEntity.builder()
                .channelCode("wechat")
                .merchantOrderId(outTradeNo)
                .channelTradeNo(transactionId)
                .success(success)
                .build();
    }

    private com.wechat.pay.java.service.payments.nativepay.NativePayService nativePayService() {
        return new com.wechat.pay.java.service.payments.nativepay.NativePayService.Builder()
                .config(config())
                .build();
    }

    private NotificationParser notificationParser() {
        return new NotificationParser(config());
    }

    private RSAAutoCertificateConfig config() {
        if (config == null) {
            synchronized (this) {
                if (config == null) {
                    config = new RSAAutoCertificateConfig.Builder()
                            .merchantId(mchId)
                            // PEM 内容注入（环境变量换行 \n 转义）；本地文件场景可用 privateKeyFromPath
                            .privateKey(privateKey)
                            .merchantSerialNumber(mchSerialNo)
                            .apiV3Key(apiV3Key)
                            .build();
                }
            }
        }
        return config;
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

}
