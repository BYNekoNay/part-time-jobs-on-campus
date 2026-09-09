package com.campus.workstudy.modules.dispute.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class DisputeVO {

    private Long id;
    private Long employmentId;
    private String jobName;
    private String initiatorType;
    private Long initiatorId;
    private String initiatorName;
    private String counterpartName;
    private String disputeType;
    private String description;
    private String materialIds;
    private String status;
    private String partyStatement;
    private String mediationRecord;
    private Long certId;
    private Boolean depositFrozen;
    private String resolution;
    private LocalDateTime createTime;
}