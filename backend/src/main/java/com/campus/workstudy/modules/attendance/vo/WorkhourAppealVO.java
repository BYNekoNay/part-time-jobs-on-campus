package com.campus.workstudy.modules.attendance.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
public class WorkhourAppealVO {

    private Long id;
    private Long workhourId;
    private Long studentId;
    private String studentName;
    private String jobName;
    private String unitName;
    private String reason;
    private BigDecimal expectedHours;
    private String status;
    private String adminRemark;
    private LocalDate periodStart;
    private LocalDate periodEnd;
    private LocalDateTime createTime;
}