package com.jianwei.feiyi.mapper;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

// 管理员操作审计日志
public interface AdminLogMapper {

    @Insert("INSERT INTO admin_log (admin_id, admin_name, action, target, detail, created_at) "
            + "VALUES (#{adminId}, #{adminName}, #{action}, #{target}, #{detail}, NOW())")
    int insert(@Param("adminId") Long adminId, @Param("adminName") String adminName,
               @Param("action") String action, @Param("target") String target, @Param("detail") String detail);

    @Select("SELECT id, admin_name AS adminName, action, target, detail, created_at AS createdAt "
            + "FROM admin_log ORDER BY created_at DESC LIMIT 100")
    List<Map<String, Object>> recent();

    @Select("SELECT COUNT(*) FROM admin_log")
    int countAll();
}
