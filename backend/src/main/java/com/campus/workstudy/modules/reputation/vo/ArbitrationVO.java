package com.campus.workstudy.modules.reputation.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class ArbitrationVO {

    private Long id;
    private Long evaluationId;
    private String jobName;
    private String applicantType;
    private Long applicantId;
    private String applicantName;
    private String targetName;
    private String reason;
    private String materialIds;
    private String status;
    private String adminRemark;
    private LocalDateTime auditTime;
    private LocalDateTime createTime;
}