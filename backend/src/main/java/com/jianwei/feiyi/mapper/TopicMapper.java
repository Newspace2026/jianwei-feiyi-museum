package com.jianwei.feiyi.mapper;

import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;
import java.util.Map;

// 专题合集
public interface TopicMapper {

    String COLUMNS = "id, title, subtitle, cover_url AS coverUrl, heritage_ids AS heritageIds, status, created_at AS createdAt";

    @Select("SELECT " + COLUMNS + " FROM topic WHERE status = 1 ORDER BY id")
    List<Map<String, Object>> findActive();

    @Select("SELECT " + COLUMNS + " FROM topic ORDER BY id")
    List<Map<String, Object>> findAll();

    @Select("SELECT " + COLUMNS + " FROM topic WHERE id = #{id}")
    Map<String, Object> findById(@Param("id") Long id);

    @Insert("INSERT INTO topic (title, subtitle, cover_url, heritage_ids, status, created_at) "
            + "VALUES (#{title}, #{subtitle}, #{coverUrl}, #{heritageIds}, #{status}, NOW())")
    int insert(@Param("title") String title, @Param("subtitle") String subtitle, @Param("coverUrl") String coverUrl,
               @Param("heritageIds") String heritageIds, @Param("status") Integer status);

    @Update("UPDATE topic SET title = #{title}, subtitle = #{subtitle}, cover_url = #{coverUrl}, "
            + "heritage_ids = #{heritageIds}, status = #{status} WHERE id = #{id}")
    int update(@Param("id") Long id, @Param("title") String title, @Param("subtitle") String subtitle,
               @Param("coverUrl") String coverUrl, @Param("heritageIds") String heritageIds,
               @Param("status") Integer status);

    @Delete("DELETE FROM topic WHERE id = #{id}")
    int delete(@Param("id") Long id);
}
