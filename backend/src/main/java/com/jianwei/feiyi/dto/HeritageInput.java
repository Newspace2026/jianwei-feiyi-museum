package com.jianwei.feiyi.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record HeritageInput(
        @NotBlank(message = "请填写项目名称")
        @Size(max = 80, message = "项目名称不能超过 80 字")
        String title,

        @NotBlank(message = "请选择项目类别")
        String category,

        @Size(max = 80, message = "地区不能超过 80 字")
        String region,

        @Size(max = 80, message = "项目级别不能超过 80 字")
        String era,

        @Size(max = 220, message = "简介不能超过 220 字")
        String summary,

        @Size(max = 5000, message = "详细介绍不能超过 5000 字")
        String description,

        @Size(max = 5000, message = "历史介绍不能超过 5000 字")
        String history,

        @Size(max = 3000, message = "传承介绍不能超过 3000 字")
        String inheritance,

        @Size(max = 500, message = "封面地址过长")
        String coverUrl,

        @Size(max = 8, message = "标识字不能超过 8 字")
        String glyph,

        @Size(max = 24)
        String accent,

        @Size(max = 300, message = "标签不能超过 300 字")
        String tags,

        Boolean featured,
        Integer numericStatus,
        String status
) {
}
