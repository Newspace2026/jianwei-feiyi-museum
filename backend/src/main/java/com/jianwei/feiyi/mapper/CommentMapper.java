package com.jianwei.feiyi.mapper;

import com.jianwei.feiyi.dto.CommentView;
import com.jianwei.feiyi.entity.Comment;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface CommentMapper {
    List<CommentView> findByHeritage(@Param("heritageId") Long heritageId, @Param("limit") int limit);

    List<CommentView> findAll();

    int insert(Comment comment);

    int delete(Long id);

    CommentView findById(Long id);

    int updateStatus(@Param("id") Long id, @Param("status") Integer status);

    int countByUser(Long userId);

    int countAll();
}
