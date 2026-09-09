package com.campus.workstudy.modules.attendance.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class CheckInRequest {

    @NotNull(message = "雇佣记录不能为空")
    private Long employmentId;
}