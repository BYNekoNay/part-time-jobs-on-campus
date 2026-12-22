package com.campus.workstudy.modules.dispute.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class DisputeCreateRequest {

    private Long employmentId;

    @NotNull(message = "纠纷类型不能为空")
    private String disputeType;

    @NotBlank(message = "纠纷描述不能为空")
    @Size(max = 500, message = "纠纷描述最多 500 字")
    private String description;

    @Size(max = 500, message = "材料编号过长")
    private String materialIds;
}