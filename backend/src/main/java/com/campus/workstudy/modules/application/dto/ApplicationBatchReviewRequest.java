package com.campus.workstudy.modules.application.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

@Data
public class ApplicationBatchReviewRequest {

    @NotEmpty(message = "报名id列表不能为空")
    @Size(max = 100, message = "单次批量审核最多 100 条")
    private List<Long> applicationIds;

    @NotNull(message = "审核结果不能为空")
    private Boolean approved;

    private String rejectReason;
}