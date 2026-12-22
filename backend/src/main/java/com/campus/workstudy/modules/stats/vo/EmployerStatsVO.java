package com.campus.workstudy.modules.stats.vo;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class EmployerStatsVO {

    private long jobTotal;
    private long jobPublished;
    private long employmentActive;
    private long employmentTotal;
    private long workhourConfirmedDays;
    private long salaryTotal;
    private long salaryPaid;
    private BigDecimal salaryPaidAmount;
    private BigDecimal depositBalance;
    private BigDecimal depositFrozenBalance;
    private long disputeTotal;
    private long disputeResolved;
}