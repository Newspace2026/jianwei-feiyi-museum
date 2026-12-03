package com.jianwei.feiyi.mapper;

import com.jianwei.feiyi.entity.HeritageItem;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface HeritageMapper {
    List<HeritageItem> search(
            @Param("category") String category,
            @Param("q") String q,
            @Param("featured") Integer featured
    );

    List<HeritageItem> findAll();

    HeritageItem findById(Long id);

    int insert(HeritageItem item);

    int update(HeritageItem item);

    int delete(Long id);

    int incrementView(Long id);

    int countActive();

    List<HeritageItem> topViewed(int limit);

    List<HeritageItem> topFavorited(int limit);
}
