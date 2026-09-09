package com.campus.workstudy.modules.dispute.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class DisputeStatementRequest {

    @NotBlank(message = "对方说明不能为空")
    private String partyStatement;

    private String materialIds;
}