package com.jianwei.feiyi.config;

import com.jianwei.feiyi.entity.Comment;
import com.jianwei.feiyi.entity.UserAccount;
import com.jianwei.feiyi.mapper.CommentMapper;
import com.jianwei.feiyi.mapper.FavoriteMapper;
import com.jianwei.feiyi.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

// 启动后自动补建两个演示账号（管理员/普通用户）；已存在则跳过，不会覆盖用户改过的密码
@Component
@RequiredArgsConstructor
public class DataInitializer implements ApplicationRunner {

    private final UserMapper userMapper;
    private final CommentMapper commentMapper;
    private final FavoriteMapper favoriteMapper;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(ApplicationArguments args) {
        UserAccount admin = createIfAbsent("馆藏管理员", "admin@feiyi.local", "Admin@123456", "ADMIN");
        UserAccount visitor = createIfAbsent("云游访客", "visitor@feiyi.local", "Visitor@123456", "USER");
        seedComments(visitor);
        seedFavorites(admin, visitor);
    }

    private UserAccount createIfAbsent(String username, String email, String password, String role) {
        UserAccount existing = userMapper.findByEmail(email);
        if (existing != null) {
            return existing;
        }
        UserAccount user = new UserAccount();
        user.setUsername(username);
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(password));
        user.setRole(role);
        user.setStatus(1);
        userMapper.insert(user);
        return userMapper.findByEmail(email);
    }

    // 评论区为空时补三条观展笔记，保证首次打开档案就能看到示例内容
    private void seedComments(UserAccount visitor) {
        if (visitor == null || commentMapper.countAll() > 0) {
            return;
        }
        insertComment(1001L, visitor, "在平江路看过一次双面绣：正面是猫、背面是鱼，隔着玻璃仍能看见丝线的光。");
        insertComment(1003L, visitor, "拉坯比想象中难得多，手一抖器型就歪了，匠人手上的“稳”确实是练出来的。");
        insertComment(1004L, visitor, "奶奶到现在还按节气腌菜，立冬那天一定要腌一坛雪里蕻，这就是活着的节气。");
    }

    private void insertComment(Long heritageId, UserAccount user, String content) {
        Comment comment = new Comment();
        comment.setHeritageId(heritageId);
        comment.setUserId(user.getId());
        comment.setUserName(user.getUsername());
        comment.setContent(content);
        comment.setStatus(1);
        commentMapper.insert(comment);
    }

    // 收藏表为空时给两个演示账号补几条收藏，让“热门榜单”和“我的收藏”首次打开就有内容
    private void seedFavorites(UserAccount admin, UserAccount visitor) {
        if (favoriteMapper.countAll() > 0) {
            return;
        }
        if (visitor != null) {
            favoriteMapper.insert(visitor.getId(), 1004L);
            favoriteMapper.insert(visitor.getId(), 1003L);
            favoriteMapper.insert(visitor.getId(), 1006L);
        }
        if (admin != null) {
            favoriteMapper.insert(admin.getId(), 1004L);
            favoriteMapper.insert(admin.getId(), 1001L);
        }
    }
}

