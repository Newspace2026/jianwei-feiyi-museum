package com.jianwei.feiyi.mapper;

import com.jianwei.feiyi.entity.ChatLog;

import java.util.List;

public interface ChatLogMapper {
    int insert(ChatLog chatLog);

    List<ChatLog> findRecent(int limit);

    List<ChatLog> findByUser(Long userId);

    int countAll();
}
