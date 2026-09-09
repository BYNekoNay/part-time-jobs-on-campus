package com.campus.workstudy.modules.auth.admin.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class EmployerAuditRequest {

    @NotNull(message = "审核结果不能为空")
    private Boolean approved;

    private String rejectReason;
}