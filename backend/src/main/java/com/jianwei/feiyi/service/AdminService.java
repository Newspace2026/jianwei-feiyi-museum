package com.jianwei.feiyi.service;

import com.jianwei.feiyi.common.BusinessException;
import com.jianwei.feiyi.dto.HeritageInput;
import com.jianwei.feiyi.entity.ChatLog;
import com.jianwei.feiyi.entity.HeritageItem;
import com.jianwei.feiyi.entity.UserAccount;
import com.jianwei.feiyi.mapper.ChatLogMapper;
import com.jianwei.feiyi.mapper.CommentMapper;
import com.jianwei.feiyi.mapper.FavoriteMapper;
import com.jianwei.feiyi.mapper.HeritageMapper;
import com.jianwei.feiyi.mapper.NoticeMapper;
import com.jianwei.feiyi.mapper.SignupMapper;
import com.jianwei.feiyi.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

// 后台业务：概览统计、馆藏增删改（含状态/精选转换）、用户启停、AI 对话记录查询
@Service
@RequiredArgsConstructor
public class AdminService {

    private final HeritageMapper heritageMapper;
    private final UserMapper userMapper;
    private final ChatLogMapper chatLogMapper;
    private final FavoriteMapper favoriteMapper;
    private final NoticeMapper noticeMapper;
    private final CommentMapper commentMapper;
    private final SignupMapper signupMapper;

    public Overview overview() {
        // “注册用户”只统计普通用户（USER），管理员不计入；对话取最近 60 条在后台展示
        List<UserAccount> users = userMapper.findAll();
        List<HeritageItem> heritage = heritageMapper.findAll();
        List<ChatLog> chats = chatLogMapper.findRecent(60);
        Map<String, Object> stats = Map.of(
                "heritage", heritageMapper.countActive(),
                "users", userMapper.countByRole("USER"),
                "chats", chatLogMapper.countAll(),
                "favorites", favoriteMapper.countAll(),
                "notices", noticeMapper.countActive(),
                "comments", commentMapper.countAll(),
                "signups", signupMapper.countAll()
        );
        return new Overview(stats, heritage, users, chats);
    }

    public List<HeritageItem> listHeritage() {
        return heritageMapper.findAll();
    }

    @Transactional
    public HeritageItem createHeritage(HeritageInput input) {
        validateCategory(input.category());
        HeritageItem item = toEntity(null, input);
        heritageMapper.insert(item);
        return heritageMapper.findById(item.getId());
    }

    @Transactional
    public HeritageItem updateHeritage(Long id, HeritageInput input) {
        HeritageItem existing = heritageMapper.findById(id);
        if (existing == null) {
            throw new BusinessException(404, "非遗项目不存在");
        }
        validateCategory(input.category());
        HeritageItem item = toEntity(id, input);
        heritageMapper.update(item);
        return heritageMapper.findById(id);
    }

    @Transactional
    public void deleteHeritage(Long id) {
        // delete 返回受影响行数，为 0 说明记录不存在；馆藏的收藏关联记录由 SQL 一并清理
        if (heritageMapper.delete(id) == 0) {
            throw new BusinessException(404, "非遗项目不存在");
        }
    }

    public List<UserAccount> listUsers() {
        return userMapper.findAll();
    }

    @Transactional
    public void setUserStatus(Long operatorId, Long userId, Integer status) {
        // 只允许 0/1；并且禁止管理员把自己停用，避免后台失去操作人
        if (!List.of(0, 1).contains(status)) {
            throw new BusinessException(400, "无效的账号状态");
        }
        UserAccount user = userMapper.findById(userId);
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }
        if (user.getId().equals(operatorId) && status == 0) {
            throw new BusinessException(400, "不能停用当前登录的管理员账号");
        }
        userMapper.updateStatus(userId, status);
    }

    public List<ChatLog> listChats() {
        return chatLogMapper.findRecent(100);
    }

    private HeritageItem toEntity(Long id, HeritageInput input) {
        // 前端用开关传布尔值（featured/status），这里统一转换数据库使用的 1/0
        HeritageItem item = new HeritageItem();
        item.setId(id);
        item.setTitle(input.title().trim());
        item.setCategory(input.category().trim());
        item.setRegion(input.region());
        item.setEra(input.era());
        item.setSummary(input.summary());
        item.setDescription(input.description());
        item.setHistory(input.history());
        item.setInheritance(input.inheritance());
        item.setCoverUrl(input.coverUrl());
        item.setGlyph(input.glyph() == null || input.glyph().isBlank() ? input.title().substring(0, 1) : input.glyph());
        item.setAccent(input.accent() == null || input.accent().isBlank() ? "cinnabar" : input.accent());
        item.setTags(input.tags());
        item.setFeatured(Boolean.TRUE.equals(input.featured()) ? 1 : 0);
        item.setStatus("HIDDEN".equalsIgnoreCase(input.status()) || Integer.valueOf(0).equals(input.numericStatus()) ? 0 : 1);
        return item;
    }

    private void validateCategory(String category) {
        List<String> categories = List.of("传统技艺", "表演艺术", "民俗节庆", "传统美术", "传统医药", "民间文学");
        if (!categories.contains(category)) {
            throw new BusinessException(400, "请选择有效的非遗类别");
        }
    }

    public record Overview(
            Map<String, Object> stats,
            List<HeritageItem> heritage,
            List<UserAccount> users,
            List<ChatLog> chats
    ) {
    }
}
