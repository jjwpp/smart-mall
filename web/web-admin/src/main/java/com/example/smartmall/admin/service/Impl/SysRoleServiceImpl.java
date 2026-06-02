package com.example.smartmall.admin.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.smartmall.admin.mapper.SysRoleMapper;
import com.example.smartmall.admin.service.SysRoleService;
import com.example.smartmall.model.entity.SysRole;
import org.springframework.stereotype.Service;

@Service
public class SysRoleServiceImpl extends ServiceImpl<SysRoleMapper, SysRole> implements SysRoleService {
}
