package com.jianwei.feiyi.mapper;

import com.jianwei.feiyi.entity.UserAccount;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface UserMapper {
    UserAccount findByEmail(String email);

    UserAccount findById(Long id);

    int insert(UserAccount user);

    List<UserAccount> findAll();

    int updateStatus(@Param("id") Long id, @Param("status") Integer status);

    int updateUsername(@Param("id") Long id, @Param("username") String username);

    int updatePassword(@Param("id") Long id, @Param("passwordHash") String passwordHash);

    int countByRole(String role);
}
