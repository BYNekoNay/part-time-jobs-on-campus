package com.campus.workstudy.modules.attendance.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class LeaveVO {

    private Long id;
    private Long employmentId;
    private String jobName;
    private String unitName;
    private Long studentId;
    private String studentName;
    private String leaveType;
    private String reason;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private String status;
    private LocalDateTime auditTime;
    private LocalDateTime createTime;
}