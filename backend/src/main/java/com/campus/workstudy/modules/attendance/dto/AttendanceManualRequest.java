package com.campus.workstudy.modules.attendance.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
public class AttendanceManualRequest {
    @NotNull(message = "雇佣记录不能为空")
    private Long employmentId;
    private LocalDate workDate;
    @NotNull(message = "签到时间不能为空")
    private LocalDateTime checkInTime;
    private LocalDateTime checkOutTime;
    private String status;
    private String unitRemark;
}
