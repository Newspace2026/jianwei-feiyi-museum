package com.jianwei.feiyi.controller;

import com.jianwei.feiyi.common.ApiResponse;
import com.jianwei.feiyi.service.HeritageService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

// 热门榜单接口：一次返回“浏览最多”和“收藏最多”两个榜单
@RestController
@RequiredArgsConstructor
public class RankingController {

    private final HeritageService heritageService;

    @GetMapping("/api/ranking")
    public ApiResponse<HeritageService.RankingData> ranking() {
        return ApiResponse.ok(heritageService.ranking());
    }
}
