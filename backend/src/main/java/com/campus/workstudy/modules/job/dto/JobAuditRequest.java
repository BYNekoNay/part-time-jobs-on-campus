package com.campus.workstudy.modules.job.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class JobAuditRequest {

    private Long jobId;

    @NotBlank(message = "审核结果不能为空")
    private String action;

    private String rejectReason;
}