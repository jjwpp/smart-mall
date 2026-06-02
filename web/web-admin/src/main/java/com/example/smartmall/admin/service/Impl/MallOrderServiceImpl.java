package com.example.smartmall.admin.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.smartmall.admin.mapper.MallOrderMapper;
import com.example.smartmall.admin.service.MallOrderService;
import com.example.smartmall.model.entity.MallOrder;
import org.springframework.stereotype.Service;

@Service
public class MallOrderServiceImpl extends ServiceImpl<MallOrderMapper, MallOrder> implements MallOrderService {
}
