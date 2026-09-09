package com.campus.workstudy.modules.application.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ApplicationCreateRequest {

    @NotNull(message = "岗位id不能为空")
    private Long jobId;

    private Long resumeId;

    private String applyReason;

    private String personalStrengths;

    private String freeTime;
}