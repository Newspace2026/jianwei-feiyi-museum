package com.jianwei.feiyi.controller;

import com.jianwei.feiyi.common.ApiResponse;
import com.jianwei.feiyi.config.AuthSession;
import com.jianwei.feiyi.service.QuizService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

// 知识闯关：抽题与排行榜公开，交卷需登录；题库维护走后台接口
@RestController
@RequiredArgsConstructor
public class QuizController {

    private final QuizService quizService;

    @GetMapping("/api/quiz/start")
    public ApiResponse<List<Map<String, Object>>> start(@RequestParam(defaultValue = "6") int size) {
        return ApiResponse.ok(quizService.start(size));
    }

    @PostMapping("/api/quiz/submit")
    public ApiResponse<Map<String, Object>> submit(@Valid @RequestBody SubmitRequest request, HttpSession session) {
        AuthSession.SessionUser user = (AuthSession.SessionUser) session.getAttribute(AuthSession.LOGIN_USER);
        return ApiResponse.ok(quizService.submit(request.answers(), user));
    }

    @GetMapping("/api/quiz/board")
    public ApiResponse<Map<String, Object>> board(HttpSession session) {
        Object current = session.getAttribute(AuthSession.LOGIN_USER);
        return ApiResponse.ok(quizService.board(current == null ? null : ((AuthSession.SessionUser) current).id()));
    }

    @GetMapping("/api/admin/quiz")
    public ApiResponse<List<Map<String, Object>>> questions() {
        return ApiResponse.ok(quizService.allQuestions());
    }

    @PostMapping("/api/admin/quiz")
    public ApiResponse<Void> add(@RequestBody QuizService.QuestionInput input) {
        quizService.addQuestion(input);
        return ApiResponse.ok();
    }

    @DeleteMapping("/api/admin/quiz/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        quizService.deleteQuestion(id);
        return ApiResponse.ok();
    }

    public record SubmitRequest(@NotEmpty(message = "请先作答") List<QuizService.Answer> answers) {
    }
}
