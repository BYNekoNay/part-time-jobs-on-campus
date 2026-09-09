package com.campus.workstudy.modules.application.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class AppealCreateRequest {

    @NotNull(message = "报名id不能为空")
    private Long applicationId;

    @NotBlank(message = "申诉理由不能为空")
    private String reason;
}