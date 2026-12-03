package com.jianwei.feiyi.config;

import com.jianwei.feiyi.mapper.AdminLogMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Map;

// 后台操作审计：只记录 /api/admin/** 下的写操作（POST/PUT/PATCH/DELETE）且执行成功的请求，
// 用拦截器统一落地，新增后台接口时不需要额外写日志代码。
@Component
@RequiredArgsConstructor
public class AdminAuditInterceptor implements HandlerInterceptor {

    private static final Map<String, String> ACTIONS = Map.of(
            "POST", "新增",
            "PUT", "修改",
            "PATCH", "变更状态",
            "DELETE", "删除"
    );

    private final AdminLogMapper adminLogMapper;

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                Object handler, Exception ex) {
        String method = request.getMethod();
        if (!ACTIONS.containsKey(method) || !request.getRequestURI().startsWith("/api/admin/")) {
            return;
        }
        if (ex != null || response.getStatus() >= 400) {
            return;
        }
        Object current = request.getSession(false) == null
                ? null : request.getSession(false).getAttribute(AuthSession.LOGIN_USER);
        if (!(current instanceof AuthSession.SessionUser)) {
            return;
        }
        AuthSession.SessionUser user = (AuthSession.SessionUser) current;
        String path = request.getRequestURI();
        String target = path.substring("/api/admin/".length());
        if (target.contains("/")) {
            target = target.substring(0, target.indexOf('/'));
        }
        // 参数只记查询串，避免把大段表单正文写进日志
        String detail = request.getQueryString() == null ? "" : request.getQueryString();
        adminLogMapper.insert(user.id(), user.username(), ACTIONS.get(method), target, detail);
    }
}
