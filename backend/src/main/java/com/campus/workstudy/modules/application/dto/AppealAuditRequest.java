package com.campus.workstudy.modules.application.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class AppealAuditRequest {

    private Long appealId;

    @NotNull(message = "处理结果不能为空")
    private Boolean approved;

    private String adminRemark;
}