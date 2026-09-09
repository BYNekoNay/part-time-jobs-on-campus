package com.campus.workstudy.modules.attendance.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class LeaveAuditRequest {

    @NotNull(message = "请假id不能为空")
    private Long leaveId;

    @NotNull(message = "审核结果不能为空")
    private Boolean approved;
}