package com.example.smartmall.user.service.Impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.smartmall.common.exception.BusinessException;
import com.example.smartmall.common.result.ResultCodeEnum;
import com.example.smartmall.model.entity.*;
import com.example.smartmall.user.mapper.*;
import com.example.smartmall.user.service.PaymentRecordService;
import jakarta.annotation.Resource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class PaymentRecordServiceImpl extends ServiceImpl<PaymentRecordMapper, PaymentRecord> implements PaymentRecordService {

    private static final Logger log = LoggerFactory.getLogger(PaymentRecordServiceImpl.class);

    @Resource
    private MallOrderMapper mallOrderMapper;

    @Resource
    private OrderItemMapper orderItemMapper;

    @Resource
    private ProductMapper productMapper;

    @Resource
    private ProductSkuMapper productSkuMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PaymentRecord pay(Long paymentRecordId) {
        PaymentRecord record = baseMapper.selectById(paymentRecordId);
        if (record == null) {
            throw new BusinessException(ResultCodeEnum.FAIL, "支付记录不存在");
        }
        if (!"UNPAID".equals(record.getStatus())) {
            throw new BusinessException(ResultCodeEnum.FAIL, "该支付记录已处理");
        }
        MallOrder order = mallOrderMapper.selectById(record.getOrderId());
        if (order == null) {
            throw new BusinessException(ResultCodeEnum.FAIL, "订单不存在");
        }
        if (!"PENDING_PAYMENT".equals(order.getStatus())) {
            throw new BusinessException(ResultCodeEnum.FAIL, "订单状态异常，无法付款");
        }
        return doPay(record, order);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PaymentRecord payByOrderId(Long orderId) {
        try {
            // 1. 查订单
            MallOrder order = mallOrderMapper.selectById(orderId);
            if (order == null) {
                throw new BusinessException(ResultCodeEnum.FAIL, "订单不存在");
            }
            if (!"PENDING_PAYMENT".equals(order.getStatus())) {
                throw new BusinessException(ResultCodeEnum.FAIL,
                        "订单状态为「" + order.getStatus() + "」，无法付款");
            }

            // 2. 查找或创建支付记录
            List<PaymentRecord> records = baseMapper.selectList(
                    new LambdaQueryWrapper<PaymentRecord>()
                            .eq(PaymentRecord::getOrderId, orderId)
                            .eq(PaymentRecord::getStatus, "UNPAID"));
            PaymentRecord record;
            if (records.isEmpty()) {
                // 校验金额
                BigDecimal amount = order.getPayAmount() != null ? order.getPayAmount() : order.getTotalAmount();
                if (amount == null) {
                    throw new BusinessException(ResultCodeEnum.FAIL, "订单金额异常，无法付款");
                }
                record = new PaymentRecord();
                record.setOrderId(orderId);
                record.setPaymentNo("PAY" + System.currentTimeMillis());
                record.setChannel("ALIPAY_SANDBOX");
                record.setAmount(amount);
                record.setStatus("UNPAID");
                baseMapper.insert(record);
                log.info("自动创建支付记录: paymentNo={} orderId={} amount={}", record.getPaymentNo(), orderId, amount);
            } else {
                record = records.get(0);
            }

            // 3. 执行付款
            return doPay(record, order);
        } catch (BusinessException e) {
            throw e; // 直接抛出业务异常
        } catch (Exception e) {
            log.error("付款失败 orderId={}: {}", orderId, e.getMessage(), e);
            throw new BusinessException(ResultCodeEnum.FAIL, "付款失败：" + e.getMessage());
        }
    }

    /**
     * 核心付款逻辑：扣库存、更新支付记录和订单状态
     */
    private PaymentRecord doPay(PaymentRecord record, MallOrder order) {
        // 扣减库存 & 增加销量
        List<OrderItem> items = orderItemMapper.selectList(
                new LambdaQueryWrapper<OrderItem>()
                        .eq(OrderItem::getOrderId, order.getId()));
        for (OrderItem oi : items) {
            Product product = productMapper.selectById(oi.getProductId());
            if (product != null) {
                int newStock = Math.max(0, product.getStock() - oi.getQuantity());
                product.setStock(newStock);
                product.setSales((product.getSales() != null ? product.getSales() : 0) + oi.getQuantity());
                productMapper.updateById(product);
            }
            if (oi.getSkuId() != null) {
                ProductSku sku = productSkuMapper.selectById(oi.getSkuId());
                if (sku != null) {
                    int newSkuStock = Math.max(0, sku.getStock() - oi.getQuantity());
                    sku.setStock(newSkuStock);
                    productSkuMapper.updateById(sku);
                }
            }
        }

        // 更新支付记录
        record.setStatus("PAID");
        record.setTradeNo("TRD" + System.currentTimeMillis());
        record.setPaidAt(LocalDateTime.now());
        baseMapper.updateById(record);

        // 更新订单状态
        order.setStatus("PAID");
        mallOrderMapper.updateById(order);

        log.info("付款成功: orderNo={} amount={} tradeNo={}", order.getOrderNo(), record.getAmount(), record.getTradeNo());
        return record;
    }
}
