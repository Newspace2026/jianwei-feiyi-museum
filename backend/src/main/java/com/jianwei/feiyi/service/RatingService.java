package com.jianwei.feiyi.service;

import com.jianwei.feiyi.common.BusinessException;
import com.jianwei.feiyi.mapper.RatingMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.Map;

// 档案五星评分
@Service
@RequiredArgsConstructor
public class RatingService {

    private final RatingMapper ratingMapper;
    private final GrowthService growthService;

    public Map<String, Object> summary(Long heritageId, Long userId) {
        Map<String, Object> data = new LinkedHashMap<>(ratingMapper.summary(heritageId));
        data.put("mine", userId == null ? 0 : (ratingMapper.myScore(heritageId, userId) == null
                ? 0 : ratingMapper.myScore(heritageId, userId)));
        return data;
    }

    @Transactional
    public Map<String, Object> rate(Long heritageId, Long userId, Integer score) {
        if (score == null || score < 1 || score > 5) {
            throw new BusinessException(400, "评分需要是 1 至 5 星");
        }
        ratingMapper.upsert(heritageId, userId, score);
        growthService.award(userId, "rating", 2, "为档案打分 " + score + " 星");
        return summary(heritageId, userId);
    }
}
