package com.example.smartmall.admin.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.smartmall.admin.mapper.PaymentRecordMapper;
import com.example.smartmall.admin.service.PaymentRecordService;
import com.example.smartmall.model.entity.PaymentRecord;
import org.springframework.stereotype.Service;

@Service
public class PaymentRecordServiceImpl extends ServiceImpl<PaymentRecordMapper, PaymentRecord> implements PaymentRecordService {
}
