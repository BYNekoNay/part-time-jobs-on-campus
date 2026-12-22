package com.campus.workstudy.modules.attendance.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
public class WorkhourVO {

    private Long id;
    private Long employmentId;
    private String jobName;
    private String unitName;
    private Long studentId;
    private String studentName;
    private BigDecimal unitPrice;
    private String settlementType;
    /** 后端按结算方式计算的预计金额（HOURLY=工时*单价，PER_SHIFT=有效出勤天数*单价） */
    private BigDecimal estimatedAmount;
    private String statPeriod;
    private LocalDate periodStart;
    private LocalDate periodEnd;
    private BigDecimal workHours;
    private String confirmStatus;
    private Long confirmedBy;
    private LocalDateTime confirmTime;
}