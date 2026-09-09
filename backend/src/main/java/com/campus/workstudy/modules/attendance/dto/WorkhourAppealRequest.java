package com.campus.workstudy.modules.attendance.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class WorkhourAppealRequest {

    @NotBlank(message = "申诉理由不能为空")
    private String reason;

    private BigDecimal expectedHours;
}