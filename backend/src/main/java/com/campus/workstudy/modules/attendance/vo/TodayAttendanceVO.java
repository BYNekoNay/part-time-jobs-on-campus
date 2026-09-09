package com.campus.workstudy.modules.attendance.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class TodayAttendanceVO {

    private Long employmentId;
    private String jobName;
    private String unitName;
    private BigDecimal salaryStandard;
    private Long attendanceId;
    private LocalDateTime checkInTime;
    private LocalDateTime checkOutTime;
    private String status;
}