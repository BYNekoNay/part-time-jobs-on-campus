package com.campus.workstudy.modules.attendance.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class CheckOutRequest {

    @NotNull(message = "考勤记录不能为空")
    private Long attendanceId;
}