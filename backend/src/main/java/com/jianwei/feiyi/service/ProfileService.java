package com.jianwei.feiyi.service;

import com.jianwei.feiyi.common.BusinessException;
import com.jianwei.feiyi.entity.UserAccount;
import com.jianwei.feiyi.entity.ViewLog;
import com.jianwei.feiyi.mapper.CommentMapper;
import com.jianwei.feiyi.mapper.FavoriteMapper;
import com.jianwei.feiyi.mapper.HeritageMapper;
import com.jianwei.feiyi.mapper.SignupMapper;
import com.jianwei.feiyi.mapper.UserMapper;
import com.jianwei.feiyi.mapper.ViewLogMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

// 个人中心业务：资料与统计、昵称修改、密码修改，以及“最近浏览”的读写
@Service
@RequiredArgsConstructor
public class ProfileService {

    private final UserMapper userMapper;
    private final HeritageMapper heritageMapper;
    private final FavoriteMapper favoriteMapper;
    private final CommentMapper commentMapper;
    private final SignupMapper signupMapper;
    private final ViewLogMapper viewLogMapper;
    private final PasswordEncoder passwordEncoder;

    public ProfileView profile(Long userId) {
        UserAccount user = require(userId);
        Map<String, Object> stats = Map.of(
                "favorites", favoriteMapper.findByUser(userId).size(),
                "comments", commentMapper.countByUser(userId),
                "signups", signupMapper.countByUser(userId),
                "history", viewLogMapper.countByUser(userId)
        );
        return new ProfileView(user.getId(), user.getUsername(), user.getEmail(), user.getRole(),
                user.getCreatedAt() == null ? null : user.getCreatedAt().toString(), stats);
    }

    @Transactional
    public ProfileView updateUsername(Long userId, String username) {
        String value = username == null ? "" : username.trim();
        if (value.length() < 2 || value.length() > 40) {
            throw new BusinessException(400, "昵称长度需要 2 至 40 个字符");
        }
        userMapper.updateUsername(userId, value);
        return profile(userId);
    }

    @Transactional
    public void changePassword(Long userId, String oldPassword, String newPassword) {
        UserAccount user = require(userId);
        if (oldPassword == null || !passwordEncoder.matches(oldPassword, user.getPasswordHash())) {
            throw new BusinessException(400, "原密码不正确");
        }
        // 新密码规则与注册保持一致：8 位以上，同时包含字母和数字
        if (newPassword == null || newPassword.length() < 8 || newPassword.length() > 72
                || !newPassword.matches("^(?=.*[A-Za-z])(?=.*\\d).+$")) {
            throw new BusinessException(400, "新密码至少 8 位，且需要同时包含字母和数字");
        }
        userMapper.updatePassword(userId, passwordEncoder.encode(newPassword));
    }

    public List<HeritageService.HeritageView> recentHistory(Long userId) {
        return viewLogMapper.findRecentHeritageIds(userId, 8).stream()
                .map(heritageMapper::findById)
                .filter(item -> item != null && item.getStatus() == 1)
                .map(HeritageService.HeritageView::from)
                .toList();
    }

    @Transactional
    public void recordView(Long userId, Long heritageId) {
        // 打开档案时落一条足迹，前端展示时按档案去重
        ViewLog log = new ViewLog();
        log.setUserId(userId);
        log.setHeritageId(heritageId);
        viewLogMapper.insert(log);
    }

    private UserAccount require(Long userId) {
        UserAccount user = userMapper.findById(userId);
        if (user == null || user.getStatus() != 1) {
            throw new BusinessException(401, "登录已失效，请重新登录");
        }
        return user;
    }

    public record ProfileView(
            Long id,
            String username,
            String email,
            String role,
            String createdAt,
            Map<String, Object> stats
    ) {
    }
}
