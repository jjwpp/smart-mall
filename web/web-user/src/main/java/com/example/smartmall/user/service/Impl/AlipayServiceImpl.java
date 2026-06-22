package com.example.smartmall.user.service.impl;

import com.alipay.api.AlipayApiException;
import com.alipay.api.AlipayClient;
import com.alipay.api.internal.util.AlipaySignature;
import com.alipay.api.request.AlipayTradePagePayRequest;
import com.alipay.api.request.AlipayTradePrecreateRequest;
import com.alipay.api.request.AlipayTradeQueryRequest;
import com.alipay.api.response.AlipayTradePrecreateResponse;
import com.alipay.api.response.AlipayTradeQueryResponse;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.smartmall.common.alipay.AlipayProperties;
import com.example.smartmall.common.exception.BusinessException;
import com.example.smartmall.common.result.ResultCodeEnum;
import com.example.smartmall.model.entity.MallOrder;
import com.example.smartmall.model.entity.PaymentRecord;
import com.example.smartmall.user.mapper.MallOrderMapper;
import com.example.smartmall.user.mapper.PaymentRecordMapper;
import com.example.smartmall.user.service.AlipayService;
import jakarta.annotation.Resource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Map;

@Service
public class AlipayServiceImpl implements AlipayService {

    private static final Logger log = LoggerFactory.getLogger(AlipayServiceImpl.class);

    @Resource
    private AlipayClient alipayClient;

    @Resource
    private AlipayProperties alipayProperties;

    @Resource
    private MallOrderMapper mallOrderMapper;

    @Resource
    private PaymentRecordMapper paymentRecordMapper;

    @Override
    public String createPayment(Long orderId) {
        // 1. 查询订单
        MallOrder order = mallOrderMapper.selectById(orderId);
        if (order == null) {
            throw new BusinessException(ResultCodeEnum.PAYMENT_ORDER_NOT_FOUND);
        }
        if (!"PENDING_PAYMENT".equals(order.getStatus())) {
            throw new BusinessException(ResultCodeEnum.PAYMENT_ORDER_STATUS_ERROR, "当前状态: " + order.getStatus());
        }

        // 2. 查询或创建支付记录
        PaymentRecord record = findOrCreateRecord(order);

        // 3. 构建支付宝支付请求
        AlipayTradePagePayRequest request = new AlipayTradePagePayRequest();
        request.setNotifyUrl(alipayProperties.getNotifyUrl());
        request.setReturnUrl(alipayProperties.getReturnUrl());

        String bizContent = String.format(
                "{\"out_trade_no\":\"%s\",\"total_amount\":\"%s\",\"subject\":\"%s\",\"product_code\":\"FAST_INSTANT_TRADE_PAY\"}",
                record.getPaymentNo(),
                order.getPayAmount().toString(),
                "SmartMall订单-" + order.getOrderNo()
        );
        request.setBizContent(bizContent);

        try {
            // 4. 调用支付宝生成支付页面表单 HTML
            return alipayClient.pageExecute(request).getBody();
        } catch (AlipayApiException e) {
            log.error("创建支付宝支付失败: orderId={}", orderId, e);
            throw new BusinessException(ResultCodeEnum.PAYMENT_CREATE_ERROR, e.getErrMsg());
        }
    }

    @Override
    public String createQrCode(Long orderId) {
        // 1. 查询订单
        MallOrder order = mallOrderMapper.selectById(orderId);
        if (order == null) {
            throw new BusinessException(ResultCodeEnum.PAYMENT_ORDER_NOT_FOUND);
        }
        if (!"PENDING_PAYMENT".equals(order.getStatus())) {
            throw new BusinessException(ResultCodeEnum.PAYMENT_ORDER_STATUS_ERROR, "当前状态: " + order.getStatus());
        }

        // 2. 查询或创建支付记录
        PaymentRecord record = findOrCreateRecord(order);

        // 如果已经有二维码且未过期（5分钟），直接返回
        if (record.getQrCode() != null && record.getQrCodeExpireTime() != null
                && record.getQrCodeExpireTime().isAfter(LocalDateTime.now())) {
            log.info("复用未过期的二维码: orderId={}", orderId);
            return record.getQrCode();
        }

        // 3. 调用支付宝预下单生成二维码
        AlipayTradePrecreateRequest request = new AlipayTradePrecreateRequest();
        request.setNotifyUrl(alipayProperties.getNotifyUrl());

        String bizContent = String.format(
                "{\"out_trade_no\":\"%s\",\"total_amount\":\"%s\",\"subject\":\"%s\"}",
                record.getPaymentNo(),
                order.getPayAmount().toString(),
                "SmartMall订单-" + order.getOrderNo()
        );
        request.setBizContent(bizContent);

        try {
            AlipayTradePrecreateResponse response = alipayClient.execute(request);
            if (response.isSuccess()) {
                String qrCode = response.getQrCode();
                // 保存二维码，设置5分钟过期
                record.setQrCode(qrCode);
                record.setQrCodeExpireTime(LocalDateTime.now().plusMinutes(5));
                paymentRecordMapper.updateById(record);
                log.info("生成支付宝二维码: orderId={} paymentNo={}", orderId, record.getPaymentNo());
                return qrCode;
            } else {
                log.error("支付宝预下单失败: code={} msg={}", response.getCode(), response.getMsg());
                throw new BusinessException(ResultCodeEnum.PAYMENT_CREATE_ERROR, response.getMsg());
            }
        } catch (AlipayApiException e) {
            log.error("创建支付宝二维码失败: orderId={}", orderId, e);
            throw new BusinessException(ResultCodeEnum.PAYMENT_CREATE_ERROR, e.getErrMsg());
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void handleNotify(Map<String, String> params) {
        // 1. 验签
        try {
            boolean signVerified = AlipaySignature.rsaCheckV1(
                    params,
                    alipayProperties.getAlipayPublicKey(),
                    "UTF-8",
                    "RSA2"
            );
            if (!signVerified) {
                log.error("支付宝回调验签失败: {}", params);
                throw new BusinessException(ResultCodeEnum.PAYMENT_SIGN_ERROR);
            }
        } catch (AlipayApiException e) {
            log.error("支付宝回调验签异常", e);
            throw new BusinessException(ResultCodeEnum.PAYMENT_SIGN_ERROR);
        }

        // 2. 获取关键参数
        String outTradeNo = params.get("out_trade_no");     // 商户订单号 = payment_no
        String tradeNo = params.get("trade_no");             // 支付宝交易号
        String tradeStatus = params.get("trade_status");     // TRADE_SUCCESS

        log.info("支付宝回调: outTradeNo={} tradeNo={} tradeStatus={}", outTradeNo, tradeNo, tradeStatus);

        // 3. 幂等检查：查找支付记录
        PaymentRecord record = paymentRecordMapper.selectOne(
                new LambdaQueryWrapper<PaymentRecord>()
                        .eq(PaymentRecord::getPaymentNo, outTradeNo)
        );
        if (record == null) {
            log.error("未找到支付记录: paymentNo={}", outTradeNo);
            return;
        }

        // 已处理过，幂等返回
        if ("PAID".equals(record.getStatus())) {
            log.info("支付记录已处理，忽略重复回调: paymentNo={}", outTradeNo);
            return;
        }

        // 4. 只处理支付成功的回调
        if (!"TRADE_SUCCESS".equals(tradeStatus)) {
            log.info("非支付成功回调，忽略: tradeStatus={}", tradeStatus);
            return;
        }

        // 5. 更新支付记录
        record.setTradeNo(tradeNo);
        record.setStatus("PAID");
        record.setPaidAt(LocalDateTime.now());
        paymentRecordMapper.updateById(record);

        // 6. 更新订单状态
        MallOrder order = mallOrderMapper.selectById(record.getOrderId());
        if (order != null && "PENDING_PAYMENT".equals(order.getStatus())) {
            MallOrder orderUpdate = new MallOrder();
            orderUpdate.setId(order.getId());
            orderUpdate.setStatus("PAID");
            mallOrderMapper.updateById(orderUpdate);
        }

        log.info("支付回调处理完成: orderId={} tradeNo={}", record.getOrderId(), tradeNo);
    }

    @Override
    public PaymentRecord queryStatus(Long orderId) {
        // 先从本地查询
        PaymentRecord record = paymentRecordMapper.selectOne(
                new LambdaQueryWrapper<PaymentRecord>()
                        .eq(PaymentRecord::getOrderId, orderId)
                        .orderByDesc(PaymentRecord::getCreatedAt)
                        .last("LIMIT 1")
        );
        if (record == null) {
            throw new BusinessException(ResultCodeEnum.PAYMENT_ORDER_NOT_FOUND);
        }

        // 如果本地状态是 UNPAID 且已有支付宝交易号，才向支付宝查询最新状态
        // tradeNo 为空说明从未实际提交到支付宝（只创建了本地记录），无需查询
        if ("UNPAID".equals(record.getStatus()) && record.getTradeNo() == null
                && record.getQrCode() != null) {
            // 只有在调用过 precreate（有二维码）或 pagePay 之后才有意义查询支付宝
        }
        if ("UNPAID".equals(record.getStatus())
                && (record.getQrCode() != null || record.getTradeNo() != null)) {
            try {
                AlipayTradeQueryRequest request = new AlipayTradeQueryRequest();
                request.setBizContent("{\"out_trade_no\":\"" + record.getPaymentNo() + "\"}");
                AlipayTradeQueryResponse response = alipayClient.execute(request);

                // 交易不存在（从未提交到支付宝）属于正常情况，直接返回本地状态
                if (!response.isSuccess() && "ACQ.TRADE_NOT_EXIST".equals(response.getSubCode())) {
                    log.debug("支付宝交易不存在（未提交）: paymentNo={}", record.getPaymentNo());
                    return record;
                }

                if (response.isSuccess() && "TRADE_SUCCESS".equals(response.getTradeStatus())) {
                    // 支付宝已支付但本地未更新，补充更新
                    record.setTradeNo(response.getTradeNo());
                    record.setStatus("PAID");
                    record.setPaidAt(LocalDateTime.now());
                    paymentRecordMapper.updateById(record);

                    // 补充更新订单状态
                    MallOrder order = mallOrderMapper.selectById(orderId);
                    if (order != null && "PENDING_PAYMENT".equals(order.getStatus())) {
                        MallOrder orderUpdate = new MallOrder();
                        orderUpdate.setId(order.getId());
                        orderUpdate.setStatus("PAID");
                        mallOrderMapper.updateById(orderUpdate);
                    }
                }
            } catch (AlipayApiException e) {
                log.warn("支付宝查询订单状态失败: orderId={}", orderId, e);
            }
        }

        return record;
    }

    /**
     * 查找已有的支付记录，不存在则创建新的
     */
    private PaymentRecord findOrCreateRecord(MallOrder order) {
        PaymentRecord record = paymentRecordMapper.selectOne(
                new LambdaQueryWrapper<PaymentRecord>()
                        .eq(PaymentRecord::getOrderId, order.getId())
                        .orderByDesc(PaymentRecord::getCreatedAt)
                        .last("LIMIT 1")
        );
        if (record == null) {
            record = new PaymentRecord();
            record.setOrderId(order.getId());
            record.setPaymentNo("PAY" + System.currentTimeMillis());
            record.setChannel("ALIPAY_SANDBOX");
            // 优先取 payAmount，为空则取 totalAmount
            java.math.BigDecimal amount = order.getPayAmount() != null ? order.getPayAmount() : order.getTotalAmount();
            if (amount == null) {
                throw new BusinessException(ResultCodeEnum.FAIL, "订单金额异常，无法创建支付");
            }
            record.setAmount(amount);
            record.setStatus("UNPAID");
            paymentRecordMapper.insert(record);
        }
        return record;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PaymentRecord queryStatusByPaymentNo(String paymentNo) {
        // 查找支付记录
        PaymentRecord record = paymentRecordMapper.selectOne(
                new LambdaQueryWrapper<PaymentRecord>()
                        .eq(PaymentRecord::getPaymentNo, paymentNo)
        );
        if (record == null) {
            log.warn("未找到支付记录: paymentNo={}", paymentNo);
            return null;
        }

        // 已支付，直接返回
        if ("PAID".equals(record.getStatus())) {
            return record;
        }

        // 向支付宝查询最新状态
        try {
            AlipayTradeQueryRequest request = new AlipayTradeQueryRequest();
            request.setBizContent("{\"out_trade_no\":\"" + paymentNo + "\"}");
            AlipayTradeQueryResponse response = alipayClient.execute(request);

            if (response.isSuccess() && "TRADE_SUCCESS".equals(response.getTradeStatus())) {
                // 更新支付记录
                record.setTradeNo(response.getTradeNo());
                record.setStatus("PAID");
                record.setPaidAt(LocalDateTime.now());
                paymentRecordMapper.updateById(record);

                // 更新订单状态
                MallOrder order = mallOrderMapper.selectById(record.getOrderId());
                if (order != null && "PENDING_PAYMENT".equals(order.getStatus())) {
                    MallOrder orderUpdate = new MallOrder();
                    orderUpdate.setId(order.getId());
                    orderUpdate.setStatus("PAID");
                    mallOrderMapper.updateById(orderUpdate);
                }
                log.info("补偿更新订单状态成功: paymentNo={} orderId={}", paymentNo, record.getOrderId());
            }
        } catch (AlipayApiException e) {
            log.warn("查询支付宝订单状态失败: paymentNo={}", paymentNo, e);
        }

        return record;
    }
}
