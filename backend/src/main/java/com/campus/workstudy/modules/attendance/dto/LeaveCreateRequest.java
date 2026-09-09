package com.campus.workstudy.modules.attendance.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class LeaveCreateRequest {

    @NotNull(message = "雇佣记录不能为空")
    private Long employmentId;

    @NotBlank(message = "请假类型不能为空")
    private String leaveType;

    @NotBlank(message = "请假原因不能为空")
    private String reason;

    @NotNull(message = "请假开始时间不能为空")
    private LocalDateTime startTime;

    @NotNull(message = "请假结束时间不能为空")
    private LocalDateTime endTime;
}