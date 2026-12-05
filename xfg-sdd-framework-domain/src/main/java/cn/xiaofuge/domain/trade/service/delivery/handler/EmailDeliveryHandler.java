package cn.xiaofuge.domain.trade.service.delivery.handler;

import cn.xiaofuge.domain.product.adapter.port.IFileDownloadTokenPort;
import cn.xiaofuge.domain.product.model.valobj.DeliveryTypeEnumVO;
import cn.xiaofuge.domain.trade.adapter.port.IEmailDeliveryPort;
import cn.xiaofuge.domain.trade.model.aggregate.OrderAggregate;
import cn.xiaofuge.domain.trade.model.entity.OrderItemEntity;
import cn.xiaofuge.domain.trade.service.delivery.DeliveryHandler;
import cn.xiaofuge.types.enums.ResponseCode;
import cn.xiaofuge.types.exception.AppException;
import com.alibaba.fastjson.JSON;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;

/**
 * 邮件交付发货策略（电子书/下载链接发送至买家邮箱，设计文档 §22）
 * <p>
 * delivery_type=email 的 SKU 由此策略交付：读子单 ext_json 邮件模板快照
 * （mailSubject/mailContent，content 含交付物下载链接，支持 {orderNo}/{skuName} 占位符），
 * 经 IEmailDeliveryPort 发送至订单快照 receiver_email；
 * 发送失败抛 2118 由编排层感知（发货补偿任务自动重试）。
 */
@Slf4j
@Component
public class EmailDeliveryHandler implements DeliveryHandler {

    /** 订单号占位符 */
    private static final String PLACEHOLDER_ORDER_NO = "{orderNo}";
    /** SKU 名称占位符 */
    private static final String PLACEHOLDER_SKU_NAME = "{skuName}";
    /** 下载链接占位符（交付时经下载令牌端口生成随机令牌 URL，文件商品 §23） */
    private static final String PLACEHOLDER_DOWNLOAD_URL = "{downloadUrl}";

    @Resource
    private IEmailDeliveryPort emailDeliveryPort;

    /** 下载令牌端口（product 域交付物文件，trade→product 同枚举引用先例） */
    @Resource
    private IFileDownloadTokenPort fileDownloadTokenPort;

    /**
     * 邮件模板（SKU ext_json 约定 schema，EMAIL 文件商品由建品策略组装）
     */
    @lombok.Data
    public static class MailTemplate {
        /** 交付物文件业务号（文件商品必填；纯文本邮件商品可空） */
        private String fileNo;
        /** 交付物原始文件名 */
        private String fileName;
        /** 邮件主题 */
        private String mailSubject;
        /** 邮件正文（含 {downloadUrl}/{orderNo}/{skuName} 占位符） */
        private String mailContent;
    }

    @Override
    public boolean match(DeliveryTypeEnumVO deliveryType) {
        return deliveryType == DeliveryTypeEnumVO.EMAIL;
    }

    @Override
    public String deliver(OrderAggregate order) {
        String receiverEmail = order.getReceiverEmail();
        if (StringUtils.isBlank(receiverEmail)) {
            log.error("邮件交付缺收件邮箱. orderNo={}", order.getOrderNo());
            throw new AppException(ResponseCode.MAIL_SEND_FAIL.getCode(),
                    ResponseCode.MAIL_SEND_FAIL.getInfo() + "（订单快照缺收件邮箱）");
        }

        OrderItemEntity item = order.getItems().get(0);
        MailTemplate template = parseTemplate(item.getExtJson());
        String subject = render(template.getMailSubject(), order, template);
        String content = render(template.getMailContent(), order, template);

        try {
            emailDeliveryPort.send(receiverEmail, subject, content);
        } catch (AppException e) {
            throw e;
        } catch (Exception e) {
            log.error("邮件发送失败. orderNo={} to={}", order.getOrderNo(), receiverEmail, e);
            throw new AppException(ResponseCode.MAIL_SEND_FAIL.getCode(),
                    ResponseCode.MAIL_SEND_FAIL.getInfo());
        }

        log.info("邮件交付发送成功. orderNo={} to={} skuId={}", order.getOrderNo(), receiverEmail, item.getSkuId());
        return "邮件已发送至 " + receiverEmail + "（主题：" + subject + "）";
    }

    /**
     * 解析子单 ext_json 邮件模板快照（缺失/解析失败抛 2118，补偿任务重试留痕管理侧可见）
     */
    private MailTemplate parseTemplate(String extJson) {
        if (StringUtils.isBlank(extJson)) {
            throw new AppException(ResponseCode.MAIL_SEND_FAIL.getCode(),
                    ResponseCode.MAIL_SEND_FAIL.getInfo() + "（SKU 邮件模板配置缺失）");
        }
        MailTemplate template;
        try {
            template = JSON.parseObject(extJson, MailTemplate.class);
        } catch (Exception e) {
            throw new AppException(ResponseCode.MAIL_SEND_FAIL.getCode(),
                    ResponseCode.MAIL_SEND_FAIL.getInfo() + "（邮件模板解析失败）");
        }
        if (template == null || StringUtils.isBlank(template.getMailSubject())
                || StringUtils.isBlank(template.getMailContent())) {
            throw new AppException(ResponseCode.MAIL_SEND_FAIL.getCode(),
                    ResponseCode.MAIL_SEND_FAIL.getInfo() + "（邮件模板缺 mailSubject/mailContent）");
        }
        return template;
    }

    /**
     * 占位符渲染：{orderNo} / {skuName} / {downloadUrl}
     * （downloadUrl：文件商品按 fileNo 生成随机令牌 URL，随邮件送达即下载凭证）
     */
    private String render(String text, OrderAggregate order, MailTemplate template) {
        String text1 = text.replace(PLACEHOLDER_ORDER_NO, order.getOrderNo())
                .replace(PLACEHOLDER_SKU_NAME, order.getItems().get(0).getSkuName());
        if (StringUtils.isNotBlank(template.getFileNo()) && text1.contains(PLACEHOLDER_DOWNLOAD_URL)) {
            text1 = text1.replace(PLACEHOLDER_DOWNLOAD_URL,
                    fileDownloadTokenPort.generateDownloadUrl(template.getFileNo(), order.getOrderNo()));
        }
        return text1;
    }

}
