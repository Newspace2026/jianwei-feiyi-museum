package com.jianwei.feiyi.controller;

import com.jianwei.feiyi.common.ApiResponse;
import com.jianwei.feiyi.common.BusinessException;
import com.jianwei.feiyi.config.AuthSession;
import com.jianwei.feiyi.entity.ChatLog;
import com.jianwei.feiyi.service.ChatService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

// AI 导览问答：不登录也能提问（记为“访客”），登录用户的提问会关联到账号并可在后台查看
@RestController
@RequestMapping("/api/chat")
@RequiredArgsConstructor
public class ChatController {

    private final ChatService chatService;

    @PostMapping
    public ApiResponse<ChatService.ChatResult> chat(
            @Valid @RequestBody ChatRequest request,
            HttpSession session
    ) {
        // Session 里可能为空，Service 会按“访客”落库
        Object value = session.getAttribute(AuthSession.LOGIN_USER);
        AuthSession.SessionUser user = value == null ? null : (AuthSession.SessionUser) value;
        // 传 session id 让服务端记住上下文，支持“它/这个”这类追问
        return ApiResponse.ok(chatService.chat(request.question(), user, session.getId()));
    }

    @GetMapping("/history")
    public ApiResponse<List<ChatLog>> history(HttpSession session) {
        Object value = session.getAttribute(AuthSession.LOGIN_USER);
        if (value == null) {
            throw new BusinessException(401, "请先登录");
        }
        AuthSession.SessionUser user = (AuthSession.SessionUser) value;
        return ApiResponse.ok(chatService.history(user.id()));
    }

    public record ChatRequest(
            @NotBlank(message = "请输入想了解的问题")
            @Size(max = 1000, message = "问题不能超过 1000 字")
            String question
    ) {
    }
}
