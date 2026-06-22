package com.example.smartmall.admin.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.smartmall.admin.mapper.SysRoleMapper;
import com.example.smartmall.admin.mapper.SysUserMapper;
import com.example.smartmall.admin.mapper.SysUserRoleMapper;
import com.example.smartmall.admin.service.LoginService;
import com.example.smartmall.admin.service.MailService;
import com.example.smartmall.common.constant.RedisConstant;
import com.example.smartmall.common.exception.BusinessException;
import com.example.smartmall.common.result.ResultCodeEnum;
import com.example.smartmall.common.util.JwtUtils;
import com.example.smartmall.model.dto.LoginResponse;
import com.example.smartmall.model.entity.SysRole;
import com.example.smartmall.model.entity.SysUser;
import com.example.smartmall.model.entity.SysUserRole;
import com.example.smartmall.admin.vo.login.CaptchaVo;
import com.example.smartmall.admin.vo.login.EmailLoginVo;
import com.example.smartmall.admin.vo.login.LoginVo;
import com.wf.captcha.SpecCaptcha;
import org.apache.commons.codec.digest.DigestUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
public class LoginServiceImpl implements LoginService {

    /** 邮箱正则 */
    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}$");

    @Autowired
    private StringRedisTemplate stringRedisTemplate;
    @Autowired
    private SysUserMapper sysUserMapper;
    @Autowired
    private SysRoleMapper sysRoleMapper;
    @Autowired
    private SysUserRoleMapper sysUserRoleMapper;
    @Autowired
    private MailService mailService;

    // ==================== 图形验证码登录 ====================

    @Override
    public CaptchaVo getCaptcha() {
        SpecCaptcha specCaptcha = new SpecCaptcha(130, 48, 4);
        String code = specCaptcha.text().toLowerCase();
        String key = RedisConstant.ADMIN_LOGIN_PREFIX + UUID.randomUUID().toString();

        stringRedisTemplate.opsForValue().set(key, code, RedisConstant.ADMIN_LOGIN_CAPTCHA_TTL_SEC, TimeUnit.SECONDS);
        return new CaptchaVo(specCaptcha.toBase64(), key);
    }

    @Override
    public String login(LoginVo loginVo) {
        // 验证码判断
        if (loginVo.getCaptchaCode() == null) {
            throw new BusinessException(ResultCodeEnum.ADMIN_CAPTCHA_CODE_NOT_FOUND);
        }
        String code = stringRedisTemplate.opsForValue().get(loginVo.getCaptchaKey());
        if (code == null) {
            throw new BusinessException(ResultCodeEnum.ADMIN_CAPTCHA_CODE_EXPIRED);
        }
        if (!code.equals(loginVo.getCaptchaCode().toLowerCase())) {
            throw new BusinessException(ResultCodeEnum.ADMIN_CAPTCHA_CODE_ERROR);
        }

        // 账号判断
        LambdaQueryWrapper<SysUser> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(SysUser::getUsername, loginVo.getUsername());
        SysUser sysUser = sysUserMapper.selectOne(queryWrapper);
        if (sysUser == null) {
            throw new BusinessException(ResultCodeEnum.ADMIN_ACCOUNT_NOT_EXIST_ERROR);
        }
        if (sysUser.getStatus() == null || sysUser.getStatus() == 0) {
            throw new BusinessException(ResultCodeEnum.ADMIN_ACCOUNT_DISABLED_ERROR);
        }

        // 密码判断 (MD5)
        if (!sysUser.getPassword().equals(DigestUtils.md5Hex(loginVo.getPassword()))) {
            throw new BusinessException(ResultCodeEnum.ADMIN_ACCOUNT_ERROR);
        }

        // 生成JWT并返回
        return JwtUtils.createToken(sysUser.getId(), sysUser.getUsername());
    }

    // ==================== 邮箱验证码登录 ====================

    @Override
    public void sendEmailCode(String email) {
        // 1. 校验邮箱格式
        if (email == null || !EMAIL_PATTERN.matcher(email).matches()) {
            throw new BusinessException(ResultCodeEnum.EMAIL_FORMAT_ERROR);
        }

        // 2. 检查发送冷却（同一邮箱60秒内只能发一次）
        String cooldownKey = RedisConstant.EMAIL_COOLDOWN_PREFIX + email;
        Boolean hasCooldown = stringRedisTemplate.hasKey(cooldownKey);
        if (Boolean.TRUE.equals(hasCooldown)) {
            throw new BusinessException(ResultCodeEnum.EMAIL_CODE_SEND_TOO_OFTEN);
        }

        // 3. 生成 6 位随机验证码
        String code = MailService.generateCode();

        // 4. 验证码存入 Redis（5分钟过期）
        String codeKey = RedisConstant.EMAIL_CODE_PREFIX + email;
        stringRedisTemplate.opsForValue().set(codeKey, code,
                RedisConstant.EMAIL_CODE_TTL_SEC, TimeUnit.SECONDS);

        // 5. 发送冷却标记（60秒）
        stringRedisTemplate.opsForValue().set(cooldownKey, "1",
                RedisConstant.EMAIL_COOLDOWN_SEC, TimeUnit.SECONDS);

        // 6. 发送邮件
        mailService.sendCode(email, code);
    }

    @Override
    @Transactional
    public LoginResponse emailLogin(EmailLoginVo vo) {
        String email = vo.getEmail();
        String code = vo.getCode();

        // 1. 校验邮箱格式
        if (email == null || !EMAIL_PATTERN.matcher(email).matches()) {
            throw new BusinessException(ResultCodeEnum.EMAIL_FORMAT_ERROR);
        }

        // 2. 校验验证码是否存在
        String codeKey = RedisConstant.EMAIL_CODE_PREFIX + email;
        String cachedCode = stringRedisTemplate.opsForValue().get(codeKey);
        if (cachedCode == null) {
            throw new BusinessException(ResultCodeEnum.EMAIL_CODE_EXPIRED);
        }

        // 3. 校验验证码是否正确
        if (!cachedCode.equals(code)) {
            throw new BusinessException(ResultCodeEnum.EMAIL_CODE_ERROR);
        }

        // 4. 验证成功，删除 Redis 中的验证码
        stringRedisTemplate.delete(codeKey);

        // 5. 根据邮箱查询用户，不存在则自动注册
        SysUser user = findOrCreateUserByEmail(email);

        // 6. 检查用户状态
        if (user.getStatus() == null || user.getStatus() == 0) {
            throw new BusinessException(ResultCodeEnum.ADMIN_ACCOUNT_DISABLED_ERROR);
        }

        // 7. 生成 JWT Token
        String token = JwtUtils.createToken(user.getId(), user.getUsername());

        // 8. 构建返回信息
        LoginResponse.UserInfo userInfo = buildUserInfo(user);
        long expiresAt = System.currentTimeMillis() + 2 * 60 * 60 * 1000L;
        return new LoginResponse(token, expiresAt, userInfo);
    }

    // ==================== 私有辅助方法 ====================

    /**
     * 根据邮箱查找用户，不存在则自动注册
     */
    private SysUser findOrCreateUserByEmail(String email) {
        // 先按邮箱查
        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SysUser::getEmail, email);
        SysUser user = sysUserMapper.selectOne(wrapper);

        if (user != null) {
            return user;
        }

        // 用户不存在 → 自动注册
        try {
            user = new SysUser();
            // 用邮箱前缀作为用户名（如果冲突则加随机后缀）
            String username = generateUsernameFromEmail(email);
            user.setUsername(username);
            user.setPassword("");  // 验证码登录无需密码
            user.setNickname(email.split("@")[0]);
            user.setEmail(email);
            user.setPhone(null);
            user.setStatus(1);
            sysUserMapper.insert(user);

            // 分配默认角色 USER
            assignDefaultRole(user.getId());

            return user;
        } catch (Exception e) {
            throw new BusinessException(ResultCodeEnum.EMAIL_AUTO_REGISTER_FAILED);
        }
    }

    /**
     * 从邮箱生成唯一用户名
     */
    private String generateUsernameFromEmail(String email) {
        String prefix = email.split("@")[0];
        // 检查是否已存在
        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SysUser::getUsername, prefix);
        if (sysUserMapper.selectCount(wrapper) == 0) {
            return prefix;
        }
        // 冲突则加随机后缀
        return prefix + "_" + (System.currentTimeMillis() % 10000);
    }

    /**
     * 分配默认角色 USER
     */
    private void assignDefaultRole(Long userId) {
        LambdaQueryWrapper<SysRole> roleWrapper = new LambdaQueryWrapper<>();
        roleWrapper.eq(SysRole::getRoleCode, "USER");
        SysRole defaultRole = sysRoleMapper.selectOne(roleWrapper);
        if (defaultRole != null) {
            SysUserRole userRole = new SysUserRole();
            userRole.setUserId(userId);
            userRole.setRoleId(defaultRole.getId());
            sysUserRoleMapper.insert(userRole);
        }
    }

    /**
     * 查询用户角色列表
     */
    private List<String> getUserRoles(Long userId) {
        LambdaQueryWrapper<SysUserRole> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SysUserRole::getUserId, userId);
        List<SysUserRole> userRoles = sysUserRoleMapper.selectList(wrapper);
        if (userRoles.isEmpty()) {
            return Collections.singletonList("USER");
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
     * 构建脱敏用户信息
     */
    private LoginResponse.UserInfo buildUserInfo(SysUser user) {
        LoginResponse.UserInfo info = new LoginResponse.UserInfo();
        info.setId(user.getId());
        info.setUsername(user.getUsername());
        info.setNickname(user.getNickname());
        info.setPhone(user.getPhone());
        info.setEmail(user.getEmail());
        info.setStatus(user.getStatus());
        info.setRoles(getUserRoles(user.getId()));
        return info;
    }
}
