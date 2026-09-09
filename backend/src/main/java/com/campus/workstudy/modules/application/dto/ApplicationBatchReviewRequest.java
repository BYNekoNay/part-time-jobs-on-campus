package com.campus.workstudy.modules.application.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

@Data
public class ApplicationBatchReviewRequest {

    @NotEmpty(message = "报名id列表不能为空")
    private List<Long> applicationIds;

    @NotNull(message = "审核结果不能为空")
    private Boolean approved;

    private String rejectReason;
}