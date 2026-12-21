package com.campus.workstudy.modules.attendance.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class WorkhourAppealRequest {

    @NotBlank(message = "申诉理由不能为空")
    private String reason;

    @DecimalMin(value = "0", message = "期望工时不能为负")
    @DecimalMax(value = "24", message = "单日期望工时不能超过 24 小时")
    private BigDecimal expectedHours;
}