package com.example.smartmall.admin.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.smartmall.admin.mapper.OrderItemMapper;
import com.example.smartmall.admin.service.OrderItemService;
import com.example.smartmall.model.entity.OrderItem;
import org.springframework.stereotype.Service;

@Service
public class OrderItemServiceImpl extends ServiceImpl<OrderItemMapper, OrderItem> implements OrderItemService {
}
