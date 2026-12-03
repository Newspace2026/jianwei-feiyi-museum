package com.jianwei.feiyi.mapper;

import com.jianwei.feiyi.entity.HeritageItem;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface FavoriteMapper {
    int exists(@Param("userId") Long userId, @Param("heritageId") Long heritageId);

    int insert(@Param("userId") Long userId, @Param("heritageId") Long heritageId);

    int delete(@Param("userId") Long userId, @Param("heritageId") Long heritageId);

    List<HeritageItem> findByUser(Long userId);

    int countByHeritage(Long heritageId);

    int countAll();
}
