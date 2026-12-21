package com.campus.workstudy.modules.dispute.dto;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class DisputeAcceptRequest {

    private Boolean freezeDeposit;

    private BigDecimal freezeAmount;
}
