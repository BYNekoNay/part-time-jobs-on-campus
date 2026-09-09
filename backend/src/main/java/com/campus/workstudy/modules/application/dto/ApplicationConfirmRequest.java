package com.campus.workstudy.modules.application.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ApplicationConfirmRequest {

    @NotNull(message = "确认结果不能为空")
    private Boolean confirmed;
}