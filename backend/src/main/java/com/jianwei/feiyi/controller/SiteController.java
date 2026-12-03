package com.jianwei.feiyi.controller;

import com.jianwei.feiyi.common.ApiResponse;
import com.jianwei.feiyi.service.HeritageService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

// 站点公共接口：首页一次请求返回精选馆藏、六大类别、近期活动和统计数字，减少前端请求次数
@RestController
@RequestMapping("/api/site")
@RequiredArgsConstructor
public class SiteController {

    private final HeritageService heritageService;

    @GetMapping("/home")
    public ApiResponse<HeritageService.HomeData> home() {
        return ApiResponse.ok(heritageService.home());
    }
}
