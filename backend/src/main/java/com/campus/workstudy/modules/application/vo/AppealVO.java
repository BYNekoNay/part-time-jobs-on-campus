package com.campus.workstudy.modules.application.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class AppealVO {

    private Long id;
    private Long applicationId;
    private Long jobId;
    private String jobName;
    private Long studentId;
    private String studentName;
    private String reason;
    private String status;
    private String adminRemark;
    private LocalDateTime deadline;
    private LocalDateTime createTime;
}