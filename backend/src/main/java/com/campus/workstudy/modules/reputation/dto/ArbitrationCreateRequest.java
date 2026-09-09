package com.campus.workstudy.modules.reputation.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ArbitrationCreateRequest {

    @NotNull(message = "评价不能为空")
    private Long evaluationId;

    @NotBlank(message = "仲裁理由不能为空")
    private String reason;

    private String materialIds;
}