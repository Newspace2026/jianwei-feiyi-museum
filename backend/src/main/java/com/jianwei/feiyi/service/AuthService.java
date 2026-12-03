package com.jianwei.feiyi.service;

import com.jianwei.feiyi.common.BusinessException;
import com.jianwei.feiyi.entity.UserAccount;
import com.jianwei.feiyi.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// 账号业务：登录校验（密码 + 状态 + 角色）、注册（邮箱唯一 + 密码加密）、按 ID 取资料
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    public UserView login(String email, String password, boolean adminOnly) {
        // 邮箱统一小写匹配；BCrypt 的 matches 负责比对明文与哈希
        UserAccount user = userMapper.findByEmail(email.trim().toLowerCase());
        if (user == null || !passwordEncoder.matches(password, user.getPasswordHash())) {
            throw new BusinessException(401, "邮箱或密码不正确");
        }
        // 被管理员停用的账号（status=0）不能登录
        if (user.getStatus() != 1) {
            throw new BusinessException(403, "该账号已停用，请联系管理员");
        }
        // 管理后台入口额外校验角色
        if (adminOnly && !"ADMIN".equals(user.getRole())) {
            throw new BusinessException(403, "该账号没有管理员权限");
        }
        return UserView.from(user);
    }

    @Transactional
    public UserView register(String username, String email, String password) {
        // 邮箱先归一化再判重，避免大小写不同重复注册
        String normalizedEmail = email.trim().toLowerCase();
        if (userMapper.findByEmail(normalizedEmail) != null) {
            throw new BusinessException(409, "该邮箱已经注册");
        }
        UserAccount user = new UserAccount();
        user.setUsername(username.trim());
        user.setEmail(normalizedEmail);
        // 数据库只存 BCrypt 哈希，不存明文密码
        user.setPasswordHash(passwordEncoder.encode(password));
        user.setRole("USER");
        user.setStatus(1);
        userMapper.insert(user);
        return UserView.from(userMapper.findByEmail(normalizedEmail));
    }

    public UserView getProfile(Long id) {
        UserAccount user = userMapper.findById(id);
        if (user == null || user.getStatus() != 1) {
            throw new BusinessException(401, "登录已失效");
        }
        return UserView.from(user);
    }

    public record UserView(
            Long id,
            String username,
            String email,
            String role,
            Integer status,
            String createdAt
    ) {
        public static UserView from(UserAccount user) {
            return new UserView(
                    user.getId(),
                    user.getUsername(),
                    user.getEmail(),
                    user.getRole(),
                    user.getStatus(),
                    user.getCreatedAt() == null ? null : user.getCreatedAt().toString()
            );
        }
    }
}
