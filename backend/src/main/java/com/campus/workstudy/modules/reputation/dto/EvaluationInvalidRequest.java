package com.campus.workstudy.modules.reputation.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class EvaluationInvalidRequest {

    @NotBlank(message = "标记原因不能为空")
    private String invalidReason;
}