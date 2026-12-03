package com.jianwei.feiyi.mapper;

import com.jianwei.feiyi.entity.ViewLog;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface ViewLogMapper {
    int insert(ViewLog log);

    List<Long> findRecentHeritageIds(@Param("userId") Long userId, @Param("limit") int limit);

    int countByUser(Long userId);
}
