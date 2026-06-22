package com.example.smartmall.user.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.smartmall.user.mapper.CartItemMapper;
import com.example.smartmall.user.service.CartItemService;
import com.example.smartmall.model.entity.CartItem;
import org.springframework.stereotype.Service;

@Service
public class CartItemServiceImpl extends ServiceImpl<CartItemMapper, CartItem> implements CartItemService {
}
