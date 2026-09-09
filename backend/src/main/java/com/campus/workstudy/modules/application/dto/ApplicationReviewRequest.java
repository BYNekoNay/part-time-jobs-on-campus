package com.campus.workstudy.modules.application.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ApplicationReviewRequest {

    @NotNull(message = "报名id不能为空")
    private Long applicationId;

    @NotNull(message = "审核结果不能为空")
    private Boolean approved;

    private String rejectReason;
}