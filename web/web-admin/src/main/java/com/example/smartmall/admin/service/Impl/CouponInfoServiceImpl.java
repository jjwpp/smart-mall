package com.example.smartmall.admin.service.Impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.smartmall.admin.mapper.CouponInfoMapper;
import com.example.smartmall.admin.service.CouponInfoService;
import com.example.smartmall.model.entity.CouponInfo;
import org.springframework.stereotype.Service;

@Service
public class CouponInfoServiceImpl extends ServiceImpl<CouponInfoMapper, CouponInfo> implements CouponInfoService {
}
