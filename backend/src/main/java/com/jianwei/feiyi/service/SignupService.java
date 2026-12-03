package com.jianwei.feiyi.service;

import com.jianwei.feiyi.common.BusinessException;
import com.jianwei.feiyi.dto.SignupView;
import com.jianwei.feiyi.entity.Activity;
import com.jianwei.feiyi.entity.ActivitySignup;
import com.jianwei.feiyi.mapper.ActivityMapper;
import com.jianwei.feiyi.mapper.CheckinCodeMapper;
import com.jianwei.feiyi.mapper.MessageMapper;
import com.jianwei.feiyi.mapper.SignupMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

// 活动预约业务：剩余席位以 activity.seats 为准，预约成功扣 1，取消退还 1；预约同时生成入场核销码
@Service
@RequiredArgsConstructor
public class SignupService {

    private final ActivityMapper activityMapper;
    private final SignupMapper signupMapper;
    private final CheckinCodeMapper checkinCodeMapper;
    private final MessageMapper messageMapper;
    private final GrowthService growthService;

    public List<ActivityView> activities(Long userId) {
        return activityMapper.findAllActive().stream()
                .map(activity -> {
                    int signedCount = signupMapper.countActiveByActivity(activity.getId());
                    boolean signed = userId != null && signupMapper.exists(activity.getId(), userId) > 0;
                    return new ActivityView(
                            activity.getId(),
                            activity.getTitle(),
                            activity.getActivityDate() == null ? null : activity.getActivityDate().toString(),
                            activity.getSeason(),
                            activity.getLocation(),
                            activity.getCategory(),
                            activity.getSeats(),
                            signedCount,
                            signed,
                            activity.getCoverUrl()
                    );
                })
                .toList();
    }

    @Transactional
    public ActivityView signup(Long activityId, Long userId) {
        Activity activity = activityMapper.findById(activityId);
        if (activity == null || activity.getStatus() != 1) {
            throw new BusinessException(404, "活动不存在或已结束");
        }
        if (signupMapper.exists(activityId, userId) > 0) {
            throw new BusinessException(409, "你已经预约过这场活动");
        }
        // 先扣席位再写记录：扣减失败说明名额已满，直接回滚
        if (activityMapper.decrementSeats(activityId) == 0) {
            throw new BusinessException(409, "该场次名额已满");
        }
        ActivitySignup signup = new ActivitySignup();
        signup.setActivityId(activityId);
        signup.setUserId(userId);
        signup.setStatus(1);
        signupMapper.insert(signup);
        String code = generateCode();
        checkinCodeMapper.insert(signup.getId(), activityId, userId, code);
        growthService.award(userId, "signup", 5, "预约「" + activity.getTitle() + "」");
        messageMapper.insert(userId, "signup", "预约成功：" + activity.getTitle(),
                activity.getActivityDate() + " 于 " + activity.getLocation() + "，入场核销码 " + code, "/profile");
        return activities(userId).stream()
                .filter(view -> view.id().equals(activityId))
                .findFirst()
                .orElseThrow();
    }

    @Transactional
    public ActivityView cancel(Long activityId, Long userId) {
        if (signupMapper.exists(activityId, userId) == 0) {
            throw new BusinessException(404, "没有找到这场活动的预约");
        }
        signupMapper.updateStatus(activityId, userId, 0);
        activityMapper.incrementSeats(activityId);
        checkinCodeMapper.invalidate(activityId, userId);
        return activities(userId).stream()
                .filter(view -> view.id().equals(activityId))
                .findFirst()
                .orElseThrow();
    }

    public List<SignupView> mySignups(Long userId) {
        List<SignupView> list = signupMapper.findByUser(userId);
        // 逐条补上核销码，前端个人中心直接展示
        for (SignupView view : list) {
            Map<String, Object> code = checkinCodeMapper.findBySignup(view.getId());
            if (code != null) {
                view.setCheckinCode(String.valueOf(code.get("code")));
                view.setChecked(Integer.parseInt(String.valueOf(code.get("status"))));
                view.setCheckedAt(code.get("checkedAt") == null ? null : String.valueOf(code.get("checkedAt")));
            }
        }
        return list;
    }

    public List<Map<String, Object>> myCodes(Long userId) {
        return checkinCodeMapper.findByUser(userId);
    }

    public List<Map<String, Object>> allCodes() {
        return checkinCodeMapper.findAll();
    }

    // 管理员现场核销：一码一次，重复核销返回 409
    @Transactional
    public Map<String, Object> checkin(String code) {
        String value = code == null ? "" : code.trim().toUpperCase();
        Map<String, Object> record = checkinCodeMapper.findByCode(value);
        if (record == null) {
            throw new BusinessException(404, "核销码不存在");
        }
        if (!"0".equals(String.valueOf(record.get("status")))) {
            throw new BusinessException(409, "该码已核销或已失效");
        }
        checkinCodeMapper.markChecked(value);
        Long userId = Long.valueOf(String.valueOf(record.get("userId")));
        growthService.award(userId, "checkin_activity", 8, "现场核销「" + record.get("title") + "」");
        messageMapper.insert(userId, "signup", "已完成入场核销",
                "「" + record.get("title") + "」核销成功，感谢到访。", "/profile");
        return checkinCodeMapper.findByCode(value);
    }

    private String generateCode() {
        String alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
        StringBuilder builder = new StringBuilder("JW");
        for (int i = 0; i < 6; i++) {
            builder.append(alphabet.charAt(ThreadLocalRandom.current().nextInt(alphabet.length())));
        }
        return builder.toString();
    }

    public List<SignupView> allSignups() {
        return signupMapper.findAll();
    }

    public record ActivityView(
            Long id,
            String title,
            String activityDate,
            String season,
            String location,
            String category,
            Integer seats,
            Integer signupCount,
            Boolean signed,
            String coverUrl
    ) {
    }
}
