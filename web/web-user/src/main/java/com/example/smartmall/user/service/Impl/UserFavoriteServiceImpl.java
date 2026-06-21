package com.example.smartmall.user.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.smartmall.model.entity.UserFavorite;
import com.example.smartmall.user.mapper.UserFavoriteMapper;
import com.example.smartmall.user.service.UserFavoriteService;
import org.springframework.stereotype.Service;

@Service
public class UserFavoriteServiceImpl extends ServiceImpl<UserFavoriteMapper, UserFavorite> implements UserFavoriteService {
}
