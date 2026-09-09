package com.campus.workstudy.modules.salary.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class SalaryAppealRequest {

    @NotNull(message = "申诉类型不能为空")
    private String appealType;

    @NotBlank(message = "申诉理由不能为空")
    private String reason;
}