package com.jianwei.feiyi.service;

import com.jianwei.feiyi.common.BusinessException;
import com.jianwei.feiyi.dto.CommentView;
import com.jianwei.feiyi.dto.SignupView;
import com.jianwei.feiyi.entity.Activity;
import com.jianwei.feiyi.entity.ChatLog;
import com.jianwei.feiyi.entity.HeritageItem;
import com.jianwei.feiyi.entity.Notice;
import com.jianwei.feiyi.entity.UserAccount;
import com.jianwei.feiyi.mapper.ActivityMapper;
import com.jianwei.feiyi.mapper.AdminLogMapper;
import com.jianwei.feiyi.mapper.ChatLogMapper;
import com.jianwei.feiyi.mapper.CommentMapper;
import com.jianwei.feiyi.mapper.FavoriteMapper;
import com.jianwei.feiyi.mapper.HeritageMapper;
import com.jianwei.feiyi.mapper.InsightMapper;
import com.jianwei.feiyi.mapper.NoticeMapper;
import com.jianwei.feiyi.mapper.QuizMapper;
import com.jianwei.feiyi.mapper.SignupMapper;
import com.jianwei.feiyi.mapper.UserMapper;
import com.jianwei.feiyi.mapper.WishMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

// 报表导出：生成带 BOM 的 UTF-8 CSV，Excel 双击即可正确显示中文
@Service
@RequiredArgsConstructor
public class ExportService {

    private final HeritageMapper heritageMapper;
    private final UserMapper userMapper;
    private final ActivityMapper activityMapper;
    private final SignupMapper signupMapper;
    private final CommentMapper commentMapper;
    private final NoticeMapper noticeMapper;
    private final ChatLogMapper chatLogMapper;
    private final FavoriteMapper favoriteMapper;
    private final WishMapper wishMapper;
    private final QuizMapper quizMapper;
    private final AdminLogMapper adminLogMapper;
    private final InsightMapper insightMapper;

    public List<Map<String, Object>> catalogue() {
        return List.of(
                Map.of("type", "heritage", "name", "非遗档案"),
                Map.of("type", "user", "name", "用户清单"),
                Map.of("type", "activity", "name", "活动排期"),
                Map.of("type", "signup", "name", "活动预约"),
                Map.of("type", "comment", "name", "观展笔记"),
                Map.of("type", "notice", "name", "站内公告"),
                Map.of("type", "chat", "name", "AI 对话记录"),
                Map.of("type", "wish", "name", "观众心愿"),
                Map.of("type", "quiz", "name", "答题记录"),
                Map.of("type", "search", "name", "搜索热词"),
                Map.of("type", "log", "name", "操作日志")
        );
    }

    public byte[] export(String type) {
        List<String> header;
        List<List<Object>> rows = new ArrayList<>();
        switch (type) {
            case "heritage" -> {
                header = List.of("编号", "名称", "类别", "地区", "级别", "浏览量", "收藏数", "状态");
                for (HeritageItem item : heritageMapper.findAll()) {
                    rows.add(row(item.getId(), item.getTitle(), item.getCategory(), item.getRegion(), item.getEra(),
                            item.getViewCount(), favoriteMapper.countByHeritage(item.getId()),
                            item.getStatus() == 1 ? "已发布" : "已下架"));
                }
            }
            case "user" -> {
                header = List.of("编号", "昵称", "邮箱", "角色", "状态", "注册时间");
                for (UserAccount user : userMapper.findAll()) {
                    rows.add(row(user.getId(), user.getUsername(), user.getEmail(), user.getRole(),
                            user.getStatus() == 1 ? "正常" : "停用", user.getCreatedAt()));
                }
            }
            case "activity" -> {
                header = List.of("编号", "活动", "节气", "日期", "地点", "类别", "剩余席位", "已预约人数");
                for (Activity activity : activityMapper.findAllActive()) {
                    rows.add(row(activity.getId(), activity.getTitle(), activity.getSeason(), activity.getActivityDate(),
                            activity.getLocation(), activity.getCategory(), activity.getSeats(),
                            signupMapper.countActiveByActivity(activity.getId())));
                }
            }
            case "signup" -> {
                header = List.of("编号", "观众", "活动", "活动日期", "地点", "状态", "预约时间");
                for (SignupView view : signupMapper.findAll()) {
                    rows.add(row(view.getId(), view.getUserName(), view.getTitle(), view.getActivityDate(),
                            view.getLocation(), view.getStatus() != null && view.getStatus() == 1 ? "已预约" : "已取消",
                            view.getCreatedAt()));
                }
            }
            case "comment" -> {
                header = List.of("编号", "档案", "观众", "内容", "状态", "时间");
                for (CommentView view : commentMapper.findAll()) {
                    rows.add(row(view.getId(), view.getHeritageTitle(), view.getUserName(), view.getContent(),
                            view.getStatus() == 1 ? "已发布" : "已隐藏", view.getCreatedAt()));
                }
            }
            case "notice" -> {
                header = List.of("编号", "级别", "标题", "正文", "状态", "创建时间");
                for (Notice notice : noticeMapper.findAll()) {
                    rows.add(row(notice.getId(), notice.getLevel(), notice.getTitle(), notice.getContent(),
                            notice.getStatus() == 1 ? "发布中" : "已下线", notice.getCreatedAt()));
                }
            }
            case "chat" -> {
                header = List.of("编号", "用户", "问题", "回答", "来源", "时间");
                for (ChatLog chat : chatLogMapper.findRecent(500)) {
                    rows.add(row(chat.getId(), chat.getUserName(), chat.getQuestion(), chat.getAnswer(),
                            chat.getSource(), chat.getCreatedAt()));
                }
            }
            case "wish" -> {
                header = List.of("编号", "许愿人", "项目", "地区", "理由", "附议数", "状态");
                for (Map<String, Object> wish : wishMapper.findAll()) {
                    rows.add(row(wish.get("id"), wish.get("userName"), wish.get("title"), wish.get("region"),
                            wish.get("reason"), wish.get("supportCount"), wish.get("status")));
                }
            }
            case "quiz" -> {
                header = List.of("编号", "用户", "得分", "总题数", "答对", "时间");
                for (Map<String, Object> record : quizMapper.findAllRecords()) {
                    rows.add(row(record.get("id"), record.get("userName"), record.get("score"),
                            record.get("total"), record.get("correct"), record.get("createdAt")));
                }
            }
            case "search" -> {
                header = List.of("关键词", "搜索次数");
                for (Map<String, Object> item : insightMapper.hotKeywords(50)) {
                    rows.add(row(item.get("keyword"), item.get("count")));
                }
            }
            case "log" -> {
                header = List.of("编号", "操作人", "动作", "对象", "详情", "时间");
                for (Map<String, Object> item : adminLogMapper.recent()) {
                    rows.add(row(item.get("id"), item.get("adminName"), item.get("action"),
                            item.get("target"), item.get("detail"), item.get("createdAt")));
                }
            }
            default -> throw new BusinessException(400, "不支持的导出类型");
        }
        return csv(header, rows);
    }

    private List<Object> row(Object... cells) {
        // 用 Arrays.asList 而非 List.of，允许字段为空
        return new ArrayList<>(java.util.Arrays.asList(cells));
    }

    private byte[] csv(List<String> header, List<List<Object>> rows) {
        StringBuilder builder = new StringBuilder("\uFEFF");
        builder.append(String.join(",", header)).append("\r\n");
        for (List<Object> row : rows) {
            List<String> cells = new ArrayList<>();
            for (Object cell : row) {
                cells.add(escape(cell));
            }
            builder.append(String.join(",", cells)).append("\r\n");
        }
        return builder.toString().getBytes(StandardCharsets.UTF_8);
    }

    private String escape(Object value) {
        String text = value == null ? "" : String.valueOf(value).replace("\r", " ").replace("\n", " ");
        return "\"" + text.replace("\"", "\"\"") + "\"";
    }
}
