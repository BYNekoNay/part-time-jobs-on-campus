package com.campus.workstudy.modules.application.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class ApplicationVO {

    private Long id;
    private Long jobId;
    private String jobName;
    private String unitName;
    private BigDecimal salaryStandard;
    private String workLocation;
    private Long studentId;
    private String studentName;
    private String applyReason;
    private String personalStrengths;
    private String freeTime;
    private String status;
    private String rejectReason;
    private LocalDateTime confirmDeadline;
    private LocalDateTime confirmTime;
    private LocalDateTime auditTime;
    private LocalDateTime createTime;
}