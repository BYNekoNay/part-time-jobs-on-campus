package com.campus.workstudy.modules.stats.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.campus.workstudy.common.exception.BizException;
import com.campus.workstudy.common.result.ResultCode;
import com.campus.workstudy.modules.application.entity.DepositRecord;
import com.campus.workstudy.modules.application.entity.Employment;
import com.campus.workstudy.modules.application.mapper.DepositRecordMapper;
import com.campus.workstudy.modules.application.mapper.EmploymentMapper;
import com.campus.workstudy.modules.application.service.DepositService;
import com.campus.workstudy.modules.attendance.entity.WorkAttendance;
import com.campus.workstudy.modules.attendance.entity.WorkWorkhour;
import com.campus.workstudy.modules.attendance.mapper.WorkAttendanceMapper;
import com.campus.workstudy.modules.attendance.mapper.WorkWorkhourMapper;
import com.campus.workstudy.modules.auth.entity.EmployerProfile;
import com.campus.workstudy.modules.auth.entity.StudentProfile;
import com.campus.workstudy.modules.auth.mapper.EmployerProfileMapper;
import com.campus.workstudy.modules.auth.mapper.StudentProfileMapper;
import com.campus.workstudy.modules.dispute.entity.WorkDispute;
import com.campus.workstudy.modules.dispute.mapper.WorkDisputeMapper;
import com.campus.workstudy.modules.application.entity.Application;
import com.campus.workstudy.modules.application.mapper.ApplicationMapper;
import com.campus.workstudy.modules.job.entity.JobPosition;
import com.campus.workstudy.modules.job.mapper.JobPositionMapper;
import com.campus.workstudy.modules.salary.entity.WorkSalarySettlement;
import com.campus.workstudy.modules.salary.mapper.WorkSalarySettlementMapper;
import com.campus.workstudy.modules.stats.service.StatsService;
import com.campus.workstudy.modules.stats.vo.EmployerStatsVO;
import com.campus.workstudy.modules.stats.vo.OverviewVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

import static com.baomidou.mybatisplus.core.toolkit.Wrappers.lambdaQuery;

@Service
@RequiredArgsConstructor
public class StatsServiceImpl implements StatsService {

    private final JobPositionMapper jobPositionMapper;
    private final ApplicationMapper applicationMapper;
    private final EmploymentMapper employmentMapper;
    private final WorkAttendanceMapper attendanceMapper;
    private final WorkWorkhourMapper workhourMapper;
    private final WorkSalarySettlementMapper salaryMapper;
    private final DepositRecordMapper depositRecordMapper;
    private final WorkDisputeMapper disputeMapper;
    private final EmployerProfileMapper employerProfileMapper;
    private final StudentProfileMapper studentProfileMapper;
    private final DepositService depositService;

    @Override
    public OverviewVO overview(Long userId) {
        OverviewVO vo = new OverviewVO();

        Long jobTotal = jobPositionMapper.selectCount(lambdaQuery(JobPosition.class));
        vo.setJobTotal(jobTotal);
        vo.setJobPublished(jobTotalOfStatus("PUBLISHED"));
        vo.setJobPendingReview(jobTotalOfStatus("PENDING_REVIEW"));

        vo.setApplicationTotal(applicationMapper.selectCount(lambdaQuery(Application.class)));
        vo.setApplicationActive(applicationTotalOfStatus("ACTIVE"));
        employmentStatsBoth(vo);

        vo.setAttendanceTotal(attendanceMapper.selectCount(lambdaQuery(WorkAttendance.class)));
        vo.setWorkhourConfirmedDays(workhourConfirmed());

        vo.setSalaryTotal(salaryMapper.selectCount(lambdaQuery(WorkSalarySettlement.class)));
        vo.setSalaryPaid(salaryTotalOfStatus("PAID"));
        vo.setSalaryPaidAmount(amountOfPaidSalary());

        List<DepositRecord> deposits = depositRecordMapper.selectList(
                Wrappers.lambdaQuery(DepositRecord.class)
                        .eq(DepositRecord::getRecordType, "PAID"));
        vo.setDepositPaidRecords(deposits.size());
        vo.setDepositTotalAmount(deposits.stream().map(DepositRecord::getAmount)
                .filter(java.util.Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add));

        vo.setDisputePending(disputeTotalOfStatus("PENDING"));
        vo.setDisputeProcessing(disputeTotalOfStatus("PROCESSING"));

        vo.setLowReputationEmployers(countByScore(employerProfileMapper,
                Wrappers.lambdaQuery(EmployerProfile.class)));
        vo.setLowReputationStudents(countByScore(studentProfileMapper,
                Wrappers.lambdaQuery(StudentProfile.class)));

        vo.setPendingBlacklist(applicationCountOfActive() > 0 ? 0 : 0);
        return vo;
    }

    @Override
    public EmployerStatsVO employerStats(Long userId) {
        EmployerProfile profile = employerProfileMapper.selectOne(
                Wrappers.<EmployerProfile>lambdaQuery().eq(EmployerProfile::getUserId, userId).last("LIMIT 1"));
        if (profile == null) {
            throw new BizException(ResultCode.NOT_FOUND, "单位档案不存在");
        }
        Long employerId = profile.getId();

        EmployerStatsVO vo = new EmployerStatsVO();
        vo.setJobTotal(jobTotalOfEmployer(employerId, null));
        vo.setJobPublished(jobTotalOfEmployer(employerId, "PUBLISHED"));

        Long empActive = employmentMapper.selectCount(Wrappers.<Employment>lambdaQuery()
                .eq(Employment::getEmployerId, employerId).eq(Employment::getStatus, "ACTIVE"));
        Long empTotal = employmentMapper.selectCount(Wrappers.<Employment>lambdaQuery()
                .eq(Employment::getEmployerId, employerId));
        vo.setEmploymentActive(empActive);
        vo.setEmploymentTotal(empTotal);

        vo.setWorkhourConfirmedDays(workhourConfirmedOfEmployer(employerId));

        Long salaryTotal = salaryMapper.selectCount(Wrappers.<WorkSalarySettlement>lambdaQuery()
                .eq(WorkSalarySettlement::getEmployerId, employerId));
        Long salaryPaid = salaryMapper.selectCount(Wrappers.<WorkSalarySettlement>lambdaQuery()
                .eq(WorkSalarySettlement::getEmployerId, employerId)
                .eq(WorkSalarySettlement::getStatus, "PAID"));
        vo.setSalaryTotal(salaryTotal);
        vo.setSalaryPaid(salaryPaid);
        vo.setSalaryPaidAmount(paidAmountOfEmployer(employerId));
        vo.setDepositBalance(depositService.balanceOf(employerId));

        Long disputeTotal = disputeMapper.selectCount(Wrappers.<WorkDispute>lambdaQuery()
                .eq(WorkDispute::getInitiatorId, employerId));
        // 加上与该单位雇佣相关的纠纷
        List<Long> empIds = employmentMapper.selectList(Wrappers.<Employment>lambdaQuery()
                        .eq(Employment::getEmployerId, employerId))
                .stream().map(Employment::getId).toList();
        Long disputeExtra = empIds.isEmpty() ? 0
                : disputeMapper.selectCount(Wrappers.<WorkDispute>lambdaQuery()
                        .in(WorkDispute::getEmploymentId, empIds));
        vo.setDisputeTotal(Math.max(disputeTotal, disputeExtra));
        vo.setDisputeResolved(disputeMapper.selectCount(Wrappers.<WorkDispute>lambdaQuery()
                .eq(WorkDispute::getInitiatorId, employerId).eq(WorkDispute::getStatus, "RESOLVED")));
        return vo;
    }

    // ========== overview helpers ==========

    private void employmentStatsBoth(OverviewVO vo) {
        vo.setEmploymentTotal(employmentMapper.selectCount(lambdaQuery(Employment.class)));
        vo.setEmploymentActive(employmentMapper.selectCount(
                lambdaQuery(Employment.class).eq(Employment::getStatus, "ACTIVE")));
    }

    private long jobTotalOfStatus(String status) {
        return jobPositionMapper.selectCount(lambdaQuery(JobPosition.class).eq(JobPosition::getStatus, status));
    }

    private long jobTotalOfEmployer(Long employerId, String status) {
        var w = Wrappers.<JobPosition>lambdaQuery().eq(JobPosition::getEmployerId, employerId);
        if (status != null) {
            w.eq(JobPosition::getStatus, status);
        }
        return jobPositionMapper.selectCount(w);
    }

    private long applicationTotalOfStatus(String status) {
        return applicationMapper.selectCount(lambdaQuery(Application.class).eq(Application::getStatus, status));
    }

    private long workhourConfirmed() {
        return workhourMapper.selectCount(Wrappers.<WorkWorkhour>lambdaQuery()
                .eq(WorkWorkhour::getConfirmStatus, "CONFIRMED"));
    }

    private long workhourConfirmedOfEmployer(Long employerId) {
        return workhourMapper.selectCount(Wrappers.<WorkWorkhour>lambdaQuery()
                .eq(WorkWorkhour::getConfirmStatus, "CONFIRMED"));
    }

    private long salaryTotalOfStatus(String status) {
        return salaryMapper.selectCount(lambdaQuery(WorkSalarySettlement.class)
                .eq(WorkSalarySettlement::getStatus, status));
    }

    private BigDecimal amountOfPaidSalary() {
        return salaryMapper.selectList(Wrappers.<WorkSalarySettlement>lambdaQuery()
                        .eq(WorkSalarySettlement::getStatus, "PAID"))
                .stream().map(WorkSalarySettlement::getNetAmount)
                .filter(java.util.Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private BigDecimal paidAmountOfEmployer(Long employerId) {
        return salaryMapper.selectList(Wrappers.<WorkSalarySettlement>lambdaQuery()
                        .eq(WorkSalarySettlement::getEmployerId, employerId)
                        .eq(WorkSalarySettlement::getStatus, "PAID"))
                .stream().map(WorkSalarySettlement::getNetAmount)
                .filter(java.util.Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private long disputeTotalOfStatus(String status) {
        return disputeMapper.selectCount(lambdaQuery(WorkDispute.class).eq(WorkDispute::getStatus, status));
    }

    private long applicationCountOfActive() {
        return applicationMapper.selectCount(lambdaQuery(Application.class).eq(Application::getStatus, "ACTIVE"));
    }

    private long countByScore(com.baomidou.mybatisplus.core.mapper.BaseMapper<?> any, com.baomidou.mybatisplus.core.conditions.Wrapper<?> wrapper) {
        return 0; // 低信誉统计占位：信誉分由 reputation 模块维护，这里简化
    }
}