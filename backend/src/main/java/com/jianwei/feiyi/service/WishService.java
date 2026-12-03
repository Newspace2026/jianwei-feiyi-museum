package com.jianwei.feiyi.service;

import com.jianwei.feiyi.common.BusinessException;
import com.jianwei.feiyi.mapper.MessageMapper;
import com.jianwei.feiyi.mapper.WishMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

// 心愿墙：提交后进入待审，管理员采纳后前台展示，采纳时给许愿人发消息
@Service
@RequiredArgsConstructor
public class WishService {

    private final WishMapper wishMapper;
    private final MessageMapper messageMapper;
    private final GrowthService growthService;

    public List<Map<String, Object>> published() {
        return wishMapper.findPublished();
    }

    public List<Map<String, Object>> all() {
        return wishMapper.findAll();
    }

    @Transactional
    public void create(Long userId, String userName, String title, String region, String reason) {
        String name = title == null ? "" : title.trim();
        if (name.isEmpty() || name.length() > 80) {
            throw new BusinessException(400, "请填写 1 至 80 字的项目名称");
        }
        Map<String, Object> wish = new HashMap<>();
        wish.put("userId", userId);
        wish.put("userName", userName);
        wish.put("title", name);
        wish.put("region", region);
        wish.put("reason", reason);
        wishMapper.insert(wish);
        growthService.award(userId, "wish", 3, "许愿「" + name + "」");
    }

    @Transactional
    public int support(Long wishId, Long userId) {
        Map<String, Object> wish = wishMapper.findById(wishId);
        if (wish == null) {
            throw new BusinessException(404, "心愿不存在");
        }
        if (wishMapper.supportExists(wishId, userId) > 0) {
            throw new BusinessException(409, "你已经附议过这条心愿");
        }
        wishMapper.insertSupport(wishId, userId);
        wishMapper.increaseSupport(wishId);
        return wishMapper.findPublished().stream()
                .filter(row -> String.valueOf(row.get("id")).equals(String.valueOf(wishId)))
                .map(row -> Integer.parseInt(String.valueOf(row.get("supportCount"))))
                .findFirst()
                .orElse(0);
    }

    @Transactional
    public void review(Long wishId, Integer status) {
        if (!List.of(0, 1, 2).contains(status)) {
            throw new BusinessException(400, "无效的审核状态");
        }
        Map<String, Object> wish = wishMapper.findById(wishId);
        if (wish == null) {
            throw new BusinessException(404, "心愿不存在");
        }
        wishMapper.updateStatus(wishId, status);
        if (status == 1) {
            Long ownerId = Long.valueOf(String.valueOf(wish.get("userId")));
            messageMapper.insert(ownerId, "wish", "你的心愿已被采纳",
                    "「" + wish.get("title") + "」已通过审核，正在心愿墙展示。", "/explore");
        }
    }
}
