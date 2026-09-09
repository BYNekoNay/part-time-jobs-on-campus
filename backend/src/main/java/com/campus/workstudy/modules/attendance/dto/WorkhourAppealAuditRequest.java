package com.campus.workstudy.modules.attendance.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class WorkhourAppealAuditRequest {

    @NotNull(message = "审核结果不能为空")
    private Boolean approved;

    private String adminRemark;
}