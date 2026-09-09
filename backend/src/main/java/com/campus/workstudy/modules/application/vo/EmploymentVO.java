package com.campus.workstudy.modules.application.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class EmploymentVO {

    private Long id;
    private Long applicationId;
    private Long jobId;
    private String jobName;
    private Long studentId;
    private String studentName;
    private Long employerId;
    private String unitName;
    private BigDecimal salaryStandard;
    private String settlementType;
    private String status;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private String depositStatus;
    private LocalDateTime createTime;
}