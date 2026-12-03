package com.jianwei.feiyi;

import com.jianwei.feiyi.config.AuthSession;
import com.jianwei.feiyi.dto.HeritageInput;
import com.jianwei.feiyi.entity.HeritageItem;
import com.jianwei.feiyi.service.AdminService;
import com.jianwei.feiyi.service.AuthService;
import com.jianwei.feiyi.service.ChatService;
import com.jianwei.feiyi.service.HeritageService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;

@ActiveProfiles("h2")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@Transactional
class BackendIntegrationTest {

    @Autowired
    private AuthService authService;

    @Autowired
    private HeritageService heritageService;

    @Autowired
    private AdminService adminService;

    @Autowired
    private ChatService chatService;

    @Test
    void seededHeritageAndDemoAccountsAreAvailable() {
        assertThat(heritageService.search(null, null, true)).isNotEmpty();

        AuthService.UserView admin = authService.login("admin@feiyi.local", "Admin@123456", true);
        assertThat(admin.role()).isEqualTo("ADMIN");

        AuthService.UserView visitor = authService.login("visitor@feiyi.local", "Visitor@123456", false);
        assertThat(visitor.role()).isEqualTo("USER");
    }

    @Test
    void aiGuideAnswersFromCuratedHeritageKnowledge() {
        AuthService.UserView visitor = authService.login("visitor@feiyi.local", "Visitor@123456", false);
        ChatService.ChatResult result = chatService.chat(
                "苏绣有什么特点？",
                new AuthSession.SessionUser(visitor.id(), visitor.username(), visitor.role())
        );

        assertThat(result.reply()).contains("苏绣");
        assertThat(result.source()).isEqualTo("curated");
        assertThat(result.matchedIds()).contains(1001L);
        assertThat(chatService.history(visitor.id())).isNotEmpty();
    }

    @Test
    void administratorCanCreateUpdateAndDeleteHeritage() {
        HeritageInput create = new HeritageInput(
                "测试非遗",
                "传统美术",
                "浙江 · 杭州",
                "测试级别",
                "用于验收管理端增删改查的测试项目。",
                "这是测试详情。",
                "这是测试历史。",
                "这是测试传承。",
                "/assets/heritage/suxiu.svg",
                "测",
                "cinnabar",
                "测试,管理",
                false,
                1,
                "ACTIVE"
        );
        HeritageItem created = adminService.createHeritage(create);
        assertThat(created.getId()).isNotNull();

        HeritageInput update = new HeritageInput(
                "测试非遗（已更新）",
                "传统美术",
                "浙江 · 杭州",
                "测试级别",
                "更新后的简介。",
                "更新后的详情。",
                "更新后的历史。",
                "更新后的传承。",
                "/assets/heritage/suxiu.svg",
                "测",
                "indigo",
                "测试,更新",
                true,
                1,
                "ACTIVE"
        );
        HeritageItem updated = adminService.updateHeritage(created.getId(), update);
        assertThat(updated.getTitle()).contains("已更新");
        assertThat(updated.getFeatured()).isEqualTo(1);

        adminService.deleteHeritage(created.getId());
        assertThat(adminService.listHeritage())
                .noneMatch(item -> item.getId().equals(created.getId()));
    }
}
