package com.campus.workstudy.modules.salary.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class SalaryCreateRequest {

    @NotNull(message = "雇佣记录不能为空")
    private Long employmentId;

    @NotNull(message = "结算周期开始不能为空")
    private LocalDate periodStart;

    @NotNull(message = "结算周期结束不能为空")
    private LocalDate periodEnd;

    @NotBlank(message = "扣除项明细不能为空（无扣除填\"无\"）")
    private String deductionDetail;

    private BigDecimal deductionAmount;
}