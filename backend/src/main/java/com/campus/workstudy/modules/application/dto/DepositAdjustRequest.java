package com.campus.workstudy.modules.application.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class DepositAdjustRequest {

    @NotNull(message = "单位id不能为空")
    private Long employerId;

    @NotNull(message = "金额不能为空")
    @DecimalMin(value = "0.01", message = "金额必须大于0")
    private BigDecimal amount;

    private String relateBiz;

    private String remark;
}