package com.campus.workstudy.modules.salary.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
public class SalarySettlementVO {

    private Long id;
    private Long employmentId;
    private Long studentId;
    private String studentName;
    private Long employerId;
    private String unitName;
    private String jobName;
    private LocalDate periodStart;
    private LocalDate periodEnd;
    private BigDecimal workHours;

    private Integer shiftCount;

    private String settlementType;
    private BigDecimal unitPrice;
    private BigDecimal grossAmount;
    private BigDecimal deductionAmount;
    private BigDecimal paidAmount;

    private BigDecimal netAmount;
    private String deductionDetail;
    private String status;
    private Long voucherId;
    private String confirmStatus;
    private LocalDateTime auditTime;
    private LocalDateTime payTime;
    private LocalDateTime createTime;
}
