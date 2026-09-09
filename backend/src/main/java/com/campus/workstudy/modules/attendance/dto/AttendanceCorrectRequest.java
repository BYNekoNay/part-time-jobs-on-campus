package com.campus.workstudy.modules.attendance.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class AttendanceCorrectRequest {

    @NotBlank(message = "修正状态不能为空")
    private String status;

    private String unitRemark;
}