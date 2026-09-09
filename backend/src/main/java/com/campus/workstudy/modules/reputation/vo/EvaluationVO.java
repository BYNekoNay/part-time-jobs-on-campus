package com.campus.workstudy.modules.reputation.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class EvaluationVO {

    private Long id;
    private Long employmentId;
    private String jobName;
    private String evaluatorType;
    private Long evaluatorId;
    private String evaluatorName;
    private Long targetId;
    private String targetName;
    private Integer dimWorkArrange;
    private Integer dimSalaryTimely;
    private Integer dimEnvironment;
    private Integer dimCommunication;
    private Integer dimAttitude;
    private Integer dimAttendance;
    private Integer dimQuality;
    private Integer avgScore;
    private String content;
    private String status;
    private String invalidReason;
    private LocalDateTime createTime;
}