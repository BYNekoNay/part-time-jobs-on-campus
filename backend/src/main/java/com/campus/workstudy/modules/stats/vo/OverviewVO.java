package com.campus.workstudy.modules.stats.vo;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class OverviewVO {

    // 岗位
    private long jobTotal;
    private long jobPublished;
    private long jobPendingReview;

    // 报名与雇佣
    private long applicationTotal;
    private long applicationActive;
    private long employmentActive;
    private long employmentTotal;

    // 考勤与工时
    private long attendanceTotal;
    private long workhourConfirmedDays;
    private BigDecimal workhourConfirmedHours;

    // 工资
    private long salaryTotal;
    private long salaryPaid;
    private BigDecimal salaryPaidAmount;

    // 保证金
    private long depositPaidRecords;
    private BigDecimal depositTotalAmount;
    private BigDecimal depositFrozenAmount;

    // 纠纷与信誉
    private long disputePending;
    private long disputeProcessing;
    private long lowReputationEmployers;
    private long lowReputationStudents;
    /** 信誉分低于 60（拟纳入黑名单）的学生数 */
    private long lowReputationBelow60;
}