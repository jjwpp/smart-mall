package com.example.smartmall.admin.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.smartmall.admin.mapper.SysRoleMapper;
import com.example.smartmall.admin.mapper.SysUserMapper;
import com.example.smartmall.admin.mapper.SysUserRoleMapper;
import com.example.smartmall.admin.service.AuthService;
import com.example.smartmall.common.exception.BusinessException;
import com.example.smartmall.common.result.ResultCodeEnum;
import com.example.smartmall.common.util.JwtUtils;
import com.example.smartmall.model.dto.LoginResponse;
import com.example.smartmall.model.dto.RegisterRequest;
import com.example.smartmall.model.entity.SysRole;
import com.example.smartmall.model.entity.SysUser;
import com.example.smartmall.model.entity.SysUserRole;
import jakarta.annotation.Resource;
import org.apache.commons.codec.digest.DigestUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 认证服务实现
 */
@Service
public class AuthServiceImpl implements AuthService {

    @Resource
    private SysUserMapper sysUserMapper;

    @Resource
    private SysRoleMapper sysRoleMapper;

    @Resource
    private SysUserRoleMapper sysUserRoleMapper;

    @Override
    @Transactional
    public void register(RegisterRequest request) {
        // 1. 检查用户名是否已存在
        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SysUser::getUsername, request.getUsername());
        if (sysUserMapper.selectCount(wrapper) > 0) {
            throw new BusinessException(ResultCodeEnum.ADMIN_ACCOUNT_EXIST_ERROR, "用户名已存在");
        }

        // 2. 检查手机号是否已存在
        if (request.getPhone() != null && !request.getPhone().isBlank()) {
            LambdaQueryWrapper<SysUser> phoneWrapper = new LambdaQueryWrapper<>();
            phoneWrapper.eq(SysUser::getPhone, request.getPhone());
            if (sysUserMapper.selectCount(phoneWrapper) > 0) {
                throw new BusinessException(ResultCodeEnum.ADMIN_ACCOUNT_EXIST_ERROR, "手机号已被注册");
            }
        }

        // 3. 创建用户
        SysUser user = new SysUser();
        user.setUsername(request.getUsername());
        user.setPassword(DigestUtils.md5Hex(request.getPassword()));
        user.setNickname(request.getNickname());
        user.setPhone(request.getPhone());
        user.setEmail(request.getEmail());
        user.setStatus(1); // 默认启用
        sysUserMapper.insert(user);

        // 4. 分配默认角色（普通用户 USER）
        LambdaQueryWrapper<SysRole> roleWrapper = new LambdaQueryWrapper<>();
        roleWrapper.eq(SysRole::getRoleCode, "USER");
        SysRole defaultRole = sysRoleMapper.selectOne(roleWrapper);

        if (defaultRole != null) {
            SysUserRole userRole = new SysUserRole();
            userRole.setUserId(user.getId());
            userRole.setRoleId(defaultRole.getId());
            sysUserRoleMapper.insert(userRole);
        }
    }

    @Override
    public LoginResponse.UserInfo validateAndGetUser(String token) {
        try {
            // 校验 Token
            if (!JwtUtils.validateToken(token)) {
                throw new BusinessException(ResultCodeEnum.TOKEN_INVALID, "Token 无效或已过期");
            }

            // 解析用户信息
            Long userId = JwtUtils.getUserId(token);
            SysUser user = sysUserMapper.selectById(userId);

            if (user == null) {
                throw new BusinessException(ResultCodeEnum.ADMIN_ACCOUNT_NOT_EXIST_ERROR, "用户不存在");
            }

            if (user.getStatus() == null || user.getStatus() == 0) {
                throw new BusinessException(ResultCodeEnum.ADMIN_ACCOUNT_DISABLED_ERROR, "该账号已被禁用");
            }

            List<String> roles = getUserRoles(userId);
            return buildUserInfo(user, roles);

        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw new BusinessException(ResultCodeEnum.TOKEN_INVALID, "Token 解析失败");
        }
    }

    // ==================== 私有辅助方法 ====================

    /**
     * 查询用户角色编码列表
     */
    private List<String> getUserRoles(Long userId) {
        LambdaQueryWrapper<SysUserRole> urWrapper = new LambdaQueryWrapper<>();
        urWrapper.eq(SysUserRole::getUserId, userId);
        List<SysUserRole> userRoles = sysUserRoleMapper.selectList(urWrapper);

        if (userRoles.isEmpty()) {
            return Collections.emptyList();
        }

        List<Long> roleIds = userRoles.stream()
                .map(SysUserRole::getRoleId)
                .collect(Collectors.toList());

        List<SysRole> roles = sysRoleMapper.selectBatchIds(roleIds);
        return roles.stream()
                .map(SysRole::getRoleCode)
                .collect(Collectors.toList());
    }

    /**
     * 构建脱敏的用户信息
     */
    private LoginResponse.UserInfo buildUserInfo(SysUser user, List<String> roles) {
        LoginResponse.UserInfo info = new LoginResponse.UserInfo();
        info.setId(user.getId());
        info.setUsername(user.getUsername());
        info.setNickname(user.getNickname());
        info.setPhone(user.getPhone());
        info.setEmail(user.getEmail());
        info.setStatus(user.getStatus());
        info.setRoles(roles);
        return info;
    }
}
