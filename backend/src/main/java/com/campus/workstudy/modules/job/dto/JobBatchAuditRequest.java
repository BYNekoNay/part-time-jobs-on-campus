package com.campus.workstudy.modules.job.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

@Data
public class JobBatchAuditRequest {

    @NotEmpty(message = "岗位id列表不能为空")
    private List<Long> jobIds;

    @NotBlank(message = "审核结果不能为空")
    private String action;

    private String rejectReason;
}