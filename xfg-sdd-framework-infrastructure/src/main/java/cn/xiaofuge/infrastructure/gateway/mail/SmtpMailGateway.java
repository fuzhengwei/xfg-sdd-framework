package cn.xiaofuge.infrastructure.gateway.mail;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

/**
 * SMTP 真实邮件网关（trade.mail.client=smtp 条件装配）
 * <p>
 * Jakarta Mail 简单文本邮件发送；凭据经 MAIL_* 环境键注入（config/framework.yml 占位符），
 * from 必须与 SMTP 账号一致（多数服务商强制校验），发送失败抛异常由策略方转 2118。
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "trade.mail.client", havingValue = "smtp")
public class SmtpMailGateway {

    private final JavaMailSender mailSender;

    /** 发件人（须与 SMTP 账号一致） */
    @Value("${trade.mail.smtp.from}")
    private String from;

    public SmtpMailGateway(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    public void send(String to, String subject, String content) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(to);
        message.setSubject(subject);
        message.setText(content);
        mailSender.send(message);
        log.info("[SMTP邮件] 发送成功. to={} subject={}", to, subject);
    }

}
