package com.jianwei.feiyi.config;

// 登录态的约定：Session 中以 LOGIN_USER 存放一个轻量用户对象（不放密码等敏感信息）
public final class AuthSession {

    public static final String LOGIN_USER = "LOGIN_USER";

    private AuthSession() {
    }

    public record SessionUser(Long id, String username, String role) {
    }
}
