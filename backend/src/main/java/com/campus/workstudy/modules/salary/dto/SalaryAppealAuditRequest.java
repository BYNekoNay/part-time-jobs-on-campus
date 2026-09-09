package com.campus.workstudy.modules.salary.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class SalaryAppealAuditRequest {

    @NotNull(message = "审核结果不能为空")
    private Boolean approved;

    private String adminRemark;
}