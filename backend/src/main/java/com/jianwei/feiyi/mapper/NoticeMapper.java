package com.jianwei.feiyi.mapper;

import com.jianwei.feiyi.entity.Notice;

import java.util.List;

public interface NoticeMapper {
    List<Notice> findActive(int limit);

    List<Notice> findAll();

    int insert(Notice notice);

    int update(Notice notice);

    int delete(Long id);

    int countActive();
}
