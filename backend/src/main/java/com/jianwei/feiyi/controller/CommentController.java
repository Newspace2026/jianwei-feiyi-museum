package com.jianwei.feiyi.controller;

import com.jianwei.feiyi.common.ApiResponse;
import com.jianwei.feiyi.config.AuthSession;
import com.jianwei.feiyi.dto.CommentView;
import com.jianwei.feiyi.service.CommunityService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

// 评论接口：列表公开，发表与删除需要登录（由 WebConfig 拦截 /api/comments/**）
@RestController
@RequiredArgsConstructor
public class CommentController {

    private final CommunityService communityService;

    @GetMapping("/api/heritage/{id}/comments")
    public ApiResponse<List<CommentView>> list(@PathVariable Long id, HttpSession session) {
        Object current = session.getAttribute(AuthSession.LOGIN_USER);
        return ApiResponse.ok(communityService.comments(id,
                current == null ? null : ((AuthSession.SessionUser) current).id()));
    }

    // 楼中楼回复
    @PostMapping("/api/comments/{id}/replies")
    public ApiResponse<List<java.util.Map<String, Object>>> reply(
            @PathVariable Long id, @Valid @RequestBody ReplyRequest request, HttpSession session) {
        return ApiResponse.ok(communityService.reply(id, request.content(), currentUser(session)));
    }

    @DeleteMapping("/api/comments/replies/{id}")
    public ApiResponse<Void> deleteReply(@PathVariable Long id, HttpSession session) {
        communityService.deleteReply(id, currentUser(session));
        return ApiResponse.ok();
    }

    // 点赞/取消点赞
    @PostMapping("/api/comments/{id}/like")
    public ApiResponse<java.util.Map<String, Object>> like(@PathVariable Long id, HttpSession session) {
        return ApiResponse.ok(communityService.like(id, currentUser(session).id()));
    }

    @PostMapping("/api/comments")
    public ApiResponse<CommentView> create(@Valid @RequestBody CommentRequest request, HttpSession session) {
        // 登录用户对指定档案发表评论，用户身份取自 Session，不信任前端传入
        return ApiResponse.ok(communityService.addComment(request.heritageId(), request.content(), currentUser(session)));
    }

    @DeleteMapping("/api/comments/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id, HttpSession session) {
        communityService.deleteComment(id, currentUser(session));
        return ApiResponse.ok();
    }

    @GetMapping("/api/admin/comments")
    public ApiResponse<List<CommentView>> allAdmin() {
        return ApiResponse.ok(communityService.allComments());
    }

    @PatchMapping("/api/admin/comments/{id}/status")
    public ApiResponse<Void> setStatus(@PathVariable Long id, @RequestBody CommentStatusRequest request) {
        communityService.setCommentStatus(id, request.status());
        return ApiResponse.ok();
    }

    @DeleteMapping("/api/admin/comments/{id}")
    public ApiResponse<Void> adminDelete(@PathVariable Long id, HttpSession session) {
        communityService.deleteComment(id, currentUser(session));
        return ApiResponse.ok();
    }

    private AuthSession.SessionUser currentUser(HttpSession session) {
        return (AuthSession.SessionUser) session.getAttribute(AuthSession.LOGIN_USER);
    }

    public record CommentRequest(@NotNull(message = "缺少档案编号") Long heritageId,
                                 @NotBlank(message = "说点什么再发布吧")
                                 @Size(max = 600, message = "评论最多 600 字") String content) {
    }

    public record CommentStatusRequest(Integer status) {
    }

    public record ReplyRequest(@NotBlank(message = "回复不能为空")
                               @Size(max = 300, message = "回复最多 300 字") String content) {
    }
}
