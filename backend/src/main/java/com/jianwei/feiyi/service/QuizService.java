package com.jianwei.feiyi.service;

import com.jianwei.feiyi.common.BusinessException;
import com.jianwei.feiyi.config.AuthSession;
import com.jianwei.feiyi.mapper.QuizMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// 知识闯关：随机抽题时不下发正确答案，交卷后由服务端逐题判分并给出解析
@Service
@RequiredArgsConstructor
public class QuizService {

    private final QuizMapper quizMapper;
    private final GrowthService growthService;

    public List<Map<String, Object>> start(int size) {
        List<Map<String, Object>> paper = new ArrayList<>();
        for (Map<String, Object> row : quizMapper.pick(Math.max(1, Math.min(size, 12)))) {
            Map<String, Object> item = new LinkedHashMap<>(row);
            item.remove("answer");
            item.remove("analysis");
            paper.add(item);
        }
        return paper;
    }

    @Transactional
    public Map<String, Object> submit(List<Answer> answers, AuthSession.SessionUser user) {
        if (answers == null || answers.isEmpty()) {
            throw new BusinessException(400, "请先作答再交卷");
        }
        int correct = 0;
        List<Map<String, Object>> review = new ArrayList<>();
        for (Answer answer : answers) {
            String right = quizMapper.answerOf(answer.id());
            boolean ok = right != null && right.equalsIgnoreCase(answer.choice());
            if (ok) {
                correct++;
            }
            review.add(Map.of("id", answer.id(), "choice", answer.choice() == null ? "" : answer.choice(),
                    "answer", right == null ? "" : right, "correct", ok));
        }
        int total = answers.size();
        int score = (int) Math.round(correct * 100.0 / total);
        quizMapper.insertRecord(user.id(), user.username(), score, total, correct);
        growthService.award(user.id(), "quiz", Math.max(1, score / 10), "知识闯关得分 " + score);
        return Map.of("score", score, "total", total, "correct", correct, "review", review,
                "best", quizMapper.bestScore(user.id()));
    }

    public Map<String, Object> board(Long userId) {
        return Map.of(
                "leaderboard", quizMapper.leaderboard(10),
                "myRecords", userId == null ? List.of() : quizMapper.myRecords(userId),
                "best", userId == null ? 0 : quizMapper.bestScore(userId)
        );
    }

    public List<Map<String, Object>> allQuestions() {
        return quizMapper.findAll();
    }

    @Transactional
    public void addQuestion(QuestionInput input) {
        String answer = input.answer() == null ? "" : input.answer().trim().toUpperCase();
        if (!List.of("A", "B", "C", "D").contains(answer)) {
            throw new BusinessException(400, "正确答案只能是 A/B/C/D");
        }
        quizMapper.insertQuestion(input.question(), input.optionA(), input.optionB(), input.optionC(),
                input.optionD(), answer, input.analysis(), input.category());
    }

    @Transactional
    public void deleteQuestion(Long id) {
        if (quizMapper.deleteQuestion(id) == 0) {
            throw new BusinessException(404, "题目不存在");
        }
    }

    public record Answer(Long id, String choice) {
    }

    public record QuestionInput(String question, String optionA, String optionB, String optionC,
                                String optionD, String answer, String analysis, String category) {
    }
}
