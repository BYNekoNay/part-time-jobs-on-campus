package com.campus.workstudy.modules.dispute.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class DisputeCreateRequest {

    private Long employmentId;

    @NotNull(message = "纠纷类型不能为空")
    private String disputeType;

    @NotBlank(message = "纠纷描述不能为空")
    private String description;

    private String materialIds;
}