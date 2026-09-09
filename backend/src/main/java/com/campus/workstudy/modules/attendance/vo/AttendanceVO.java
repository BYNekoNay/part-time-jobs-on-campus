package com.campus.workstudy.modules.attendance.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
public class AttendanceVO {

    private Long id;
    private Long employmentId;
    private String jobName;
    private String unitName;
    private Long studentId;
    private String studentName;
    private LocalDate workDate;
    private LocalDateTime checkInTime;
    private LocalDateTime checkOutTime;
    private BigDecimal workHours;
    private String status;
    private String unitRemark;
    private Long correctedBy;
    private LocalDateTime correctedTime;
}