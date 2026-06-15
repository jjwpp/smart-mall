package com.example.smartmall.admin.service;

import com.example.smartmall.common.exception.BusinessException;
import com.example.smartmall.common.result.ResultCodeEnum;
import jakarta.annotation.Resource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import java.util.concurrent.ThreadLocalRandom;

/**
 * 邮件发送服务 — 发送验证码等通知邮件
 */
@Service
public class MailService {

    private static final Logger log = LoggerFactory.getLogger(MailService.class);

    @Resource
    private JavaMailSender mailSender;

    @Value("${spring.mail.username}")
    private String from;

    /** 验证码邮件主题 */
    private static final String EMAIL_SUBJECT = "【Smart Mall】登录验证码";

    /** 验证码邮件模板 */
    private static final String EMAIL_TEMPLATE = """
            【Smart Mall 智能购物商城】

            您的登录验证码为：%s

            验证码 5 分钟内有效，请勿泄露给他人。

            如非本人操作，请忽略此邮件。
            """;

    /**
     * 生成 6 位随机数字验证码
     */
    public static String generateCode() {
        int code = ThreadLocalRandom.current().nextInt(100000, 999999);
        return String.valueOf(code);
    }

    /**
     * 发送验证码邮件
     * @param to   收件人邮箱
     * @param code 6位验证码
     */
    public void sendCode(String to, String code) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(from);
            message.setTo(to);
            message.setSubject(EMAIL_SUBJECT);
            message.setText(String.format(EMAIL_TEMPLATE, code));

            mailSender.send(message);
            log.info("验证码邮件已发送 -> {}", to);
        } catch (Exception e) {
            log.error("邮件发送失败 -> {}: {}", to, e.getMessage());
            throw new BusinessException(ResultCodeEnum.EMAIL_CODE_SEND_FAILED);
        }
    }
}
