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
    private String statPeriod;
    private LocalDate periodStart;
    private LocalDate periodEnd;
    private BigDecimal workHours;
    private String confirmStatus;
    private Long confirmedBy;
    private LocalDateTime confirmTime;
}