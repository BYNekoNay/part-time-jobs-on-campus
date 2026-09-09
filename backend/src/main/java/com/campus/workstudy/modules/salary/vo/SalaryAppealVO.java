package com.campus.workstudy.modules.salary.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class SalaryAppealVO {

    private Long id;
    private Long settlementId;
    private Long studentId;
    private String studentName;
    private String jobName;
    private String unitName;
    private String appealType;
    private String reason;
    private String status;
    private String adminRemark;
    private LocalDateTime createTime;
}