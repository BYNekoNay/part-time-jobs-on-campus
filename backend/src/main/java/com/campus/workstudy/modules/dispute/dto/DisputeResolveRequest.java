package com.campus.workstudy.modules.dispute.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class DisputeResolveRequest {

    @NotBlank(message = "处理结论不能为空")
    private String resolution;

    @NotBlank(message = "调解记录不能为空")
    private String mediationRecord;

    private Long certId;

    private BigDecimal refundAmount;

    private BigDecimal deductAmount;
}
