package com.jianwei.feiyi.service;

import com.jianwei.feiyi.common.BusinessException;
import com.jianwei.feiyi.entity.HeritageItem;
import com.jianwei.feiyi.mapper.HeritageMapper;
import com.jianwei.feiyi.mapper.TopicMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

// 专题合集：专题保存档案编号串，读取时按顺序装配档案卡片
@Service
@RequiredArgsConstructor
public class TopicService {

    private final TopicMapper topicMapper;
    private final HeritageMapper heritageMapper;

    public List<Map<String, Object>> list() {
        List<Map<String, Object>> result = new ArrayList<>();
        for (Map<String, Object> topic : topicMapper.findActive()) {
            result.add(withItems(topic));
        }
        return result;
    }

    public Map<String, Object> detail(Long id) {
        Map<String, Object> topic = topicMapper.findById(id);
        if (topic == null || !"1".equals(String.valueOf(topic.get("status")))) {
            throw new BusinessException(404, "专题不存在");
        }
        return withItems(topic);
    }

    public List<Map<String, Object>> all() {
        return topicMapper.findAll();
    }

    @Transactional
    public void save(Long id, TopicInput input) {
        String ids = input.heritageIds() == null ? "" : input.heritageIds().replaceAll("\\s", "");
        if (ids.isBlank()) {
            throw new BusinessException(400, "请至少选择一个档案编号");
        }
        int status = input.status() == null ? 1 : input.status();
        if (id == null) {
            topicMapper.insert(input.title(), input.subtitle(), input.coverUrl(), ids, status);
        } else if (topicMapper.update(id, input.title(), input.subtitle(), input.coverUrl(), ids, status) == 0) {
            throw new BusinessException(404, "专题不存在");
        }
    }

    @Transactional
    public void delete(Long id) {
        if (topicMapper.delete(id) == 0) {
            throw new BusinessException(404, "专题不存在");
        }
    }

    private Map<String, Object> withItems(Map<String, Object> topic) {
        List<HeritageService.HeritageView> items = new ArrayList<>();
        String ids = String.valueOf(topic.get("heritageIds"));
        for (String raw : Arrays.asList(ids.split(","))) {
            if (raw.isBlank()) {
                continue;
            }
            HeritageItem item = heritageMapper.findById(Long.valueOf(raw.trim()));
            if (item != null && item.getStatus() == 1) {
                items.add(HeritageService.HeritageView.from(item));
            }
        }
        topic.put("items", items);
        topic.put("count", items.size());
        return topic;
    }

    public record TopicInput(String title, String subtitle, String coverUrl, String heritageIds, Integer status) {
    }
}
