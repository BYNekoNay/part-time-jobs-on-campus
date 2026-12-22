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
import com.campus.workstudy.modules.job.entity.JobCategory;
import com.campus.workstudy.modules.job.entity.JobPosition;
import com.campus.workstudy.modules.job.mapper.JobCategoryMapper;
import com.campus.workstudy.modules.job.mapper.JobPositionMapper;
import com.campus.workstudy.modules.salary.entity.WorkSalarySettlement;
import com.campus.workstudy.modules.salary.mapper.WorkSalarySettlementMapper;
import com.campus.workstudy.modules.stats.service.StatsService;
import com.campus.workstudy.modules.stats.vo.EmployerStatsVO;
import com.campus.workstudy.modules.stats.vo.JobDistributionVO;
import com.campus.workstudy.modules.stats.vo.OverviewVO;
import com.campus.workstudy.modules.stats.vo.SalaryTrendVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static com.baomidou.mybatisplus.core.toolkit.Wrappers.lambdaQuery;

@Service
@RequiredArgsConstructor
public class StatsServiceImpl implements StatsService {

    private final JobPositionMapper jobPositionMapper;
    private final JobCategoryMapper jobCategoryMapper;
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
        vo.setApplicationActive(applicationMapper.selectCount(lambdaQuery(Application.class)
                .in(Application::getStatus, List.of("PENDING_REVIEW", "AWAIT_STUDENT_CONFIRM", "ACTIVE", "APPEALING"))));
        employmentStatsBoth(vo);

        vo.setAttendanceTotal(attendanceMapper.selectCount(lambdaQuery(WorkAttendance.class)
                .isNotNull(WorkAttendance::getCheckInTime)
                .ne(WorkAttendance::getStatus, "LEAVE_APPROVED")));
        vo.setWorkhourConfirmedDays(workhourConfirmed());
        vo.setWorkhourConfirmedHours(workhourConfirmedHours());

        vo.setSalaryTotal(salaryMapper.selectCount(lambdaQuery(WorkSalarySettlement.class)));
        vo.setSalaryPaid(salaryTotalOfStatus("PAID"));
        vo.setSalaryPaidAmount(amountOfPaidSalary());

        List<DepositRecord> deposits = depositRecordMapper.selectList(
                Wrappers.lambdaQuery(DepositRecord.class)
                        .eq(DepositRecord::getRecordType, "PAID"));
        vo.setDepositPaidRecords(deposits.size());
        // 保证金总额取每个单位最新账户余额（可用+冻结），退还/扣减后同步变化
        List<DepositRecord> allRecords = depositRecordMapper.selectList(Wrappers.lambdaQuery(DepositRecord.class)
                .orderByAsc(DepositRecord::getId));
        Map<Long, DepositRecord> latestByEmployer = new LinkedHashMap<>();
        for (DepositRecord record : allRecords) {
            latestByEmployer.put(record.getEmployerId(), record);
        }
        BigDecimal totalAvailable = BigDecimal.ZERO;
        BigDecimal totalFrozen = BigDecimal.ZERO;
        for (DepositRecord latest : latestByEmployer.values()) {
            BigDecimal av = latest.getAvailableBalance() != null ? latest.getAvailableBalance()
                    : (latest.getBalance() == null ? BigDecimal.ZERO : latest.getBalance());
            BigDecimal fr = latest.getFrozenBalance() == null ? BigDecimal.ZERO : latest.getFrozenBalance();
            totalAvailable = totalAvailable.add(av);
            totalFrozen = totalFrozen.add(fr);
        }
        vo.setDepositTotalAmount(totalAvailable.add(totalFrozen));
        vo.setDepositFrozenAmount(totalFrozen);

        vo.setDisputePending(disputeTotalOfStatus("PENDING"));
        vo.setDisputeProcessing(disputeTotalOfStatus("PROCESSING"));

        vo.setLowReputationEmployers(countBelowScore(employerProfileMapper, 80));
        vo.setLowReputationStudents(countBelowScore(studentProfileMapper, 80));

        vo.setLowReputationBelow60(countBelowScore(studentProfileMapper, 60));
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
        vo.setDepositFrozenBalance(depositService.frozenOf(employerId));

        // 与该单位相关的纠纷 = 本单位发起的 或 关联本单位的雇佣
        List<Long> empIds = employmentMapper.selectList(Wrappers.<Employment>lambdaQuery()
                        .eq(Employment::getEmployerId, employerId))
                .stream().map(Employment::getId).toList();
        var disputeWrapper = Wrappers.<WorkDispute>lambdaQuery()
                .and(w -> {
                    w.and(own -> own.eq(WorkDispute::getInitiatorType, "EMPLOYER")
                            .eq(WorkDispute::getInitiatorId, employerId));
                    if (!empIds.isEmpty()) {
                        w.or(x -> x.in(WorkDispute::getEmploymentId, empIds));
                    }
                });
        vo.setDisputeTotal(disputeMapper.selectCount(disputeWrapper));
        var resolvedWrapper = Wrappers.<WorkDispute>lambdaQuery()
                .eq(WorkDispute::getStatus, "RESOLVED")
                .and(w -> {
                    w.and(own -> own.eq(WorkDispute::getInitiatorType, "EMPLOYER")
                            .eq(WorkDispute::getInitiatorId, employerId));
                    if (!empIds.isEmpty()) {
                        w.or(x -> x.in(WorkDispute::getEmploymentId, empIds));
                    }
                });
        vo.setDisputeResolved(disputeMapper.selectCount(resolvedWrapper));
        return vo;
    }

    @Override
    public List<JobDistributionVO> jobDistribution(Long userId, String userType) {
        var jobQuery = Wrappers.<JobPosition>lambdaQuery().eq(JobPosition::getStatus, "PUBLISHED");
        if (!"ADMIN".equals(userType)) {
            EmployerProfile profile = employerProfileMapper.selectOne(
                    Wrappers.<EmployerProfile>lambdaQuery().eq(EmployerProfile::getUserId, userId).last("LIMIT 1"));
            if (profile == null) {
                throw new BizException(ResultCode.NOT_FOUND, "单位档案不存在");
            }
            jobQuery.eq(JobPosition::getEmployerId, profile.getId());
        }
        List<JobPosition> jobs = jobPositionMapper.selectList(jobQuery);
        if (jobs.isEmpty()) {
            return List.of();
        }
        Map<Long, Long> counts = jobs.stream()
                .collect(Collectors.groupingBy(JobPosition::getCategoryId, Collectors.counting()));
        Set<Long> catIds = counts.keySet();
        Map<Long, String> catNames = catIds.isEmpty() ? Map.of()
                : jobCategoryMapper.selectBatchIds(catIds).stream()
                        .collect(Collectors.toMap(JobCategory::getId, JobCategory::getCategoryName, (a, b) -> a));
        return counts.entrySet().stream()
                .map(e -> {
                    JobDistributionVO vo = new JobDistributionVO();
                    vo.setCategoryName(catNames.getOrDefault(e.getKey(), "未分类"));
                    vo.setCount(e.getValue());
                    return vo;
                })
                .sorted(Comparator.comparing(JobDistributionVO::getCount).reversed())
                .toList();
    }

    @Override
    public List<SalaryTrendVO> salaryTrend(Long userId, String userType, int weeks) {
        if (weeks <= 0 || weeks > 52) {
            weeks = 8;
        }
        LocalDate today = LocalDate.now();
        LocalDate weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        var salaryQuery = Wrappers.<WorkSalarySettlement>lambdaQuery()
                .eq(WorkSalarySettlement::getStatus, "PAID");
        if (!"ADMIN".equals(userType)) {
            EmployerProfile profile = employerProfileMapper.selectOne(
                    Wrappers.<EmployerProfile>lambdaQuery().eq(EmployerProfile::getUserId, userId).last("LIMIT 1"));
            if (profile == null) {
                throw new BizException(ResultCode.NOT_FOUND, "单位档案不存在");
            }
            salaryQuery.eq(WorkSalarySettlement::getEmployerId, profile.getId());
        }
        List<WorkSalarySettlement> paid = salaryMapper.selectList(salaryQuery);
        LocalDate windowStart = weekStart.minusWeeks(weeks - 1L);
        Map<String, BigDecimal> byWeek = new LinkedHashMap<>();
        for (int i = weeks - 1; i >= 0; i--) {
            LocalDate ws = weekStart.minusWeeks(i);
            String label = ws.format(DateTimeFormatter.ofPattern("MM-dd"));
            byWeek.put(label, BigDecimal.ZERO);
        }
        for (WorkSalarySettlement st : paid) {
            java.time.LocalDateTime paidTime = st.getPayTime() != null ? st.getPayTime()
                    : (st.getUpdateTime() != null ? st.getUpdateTime() : st.getCreateTime());
            if (paidTime == null) {
                continue;
            }
            LocalDate paidDate = paidTime.toLocalDate();
            if (paidDate.isBefore(windowStart) || paidDate.isAfter(today)) {
                continue;
            }
            String label = paidDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                    .format(DateTimeFormatter.ofPattern("MM-dd"));
            BigDecimal amount = st.getPaidAmount() != null ? st.getPaidAmount()
                    : (st.getNetAmount() == null ? BigDecimal.ZERO : st.getNetAmount());
            if (byWeek.containsKey(label)) {
                byWeek.computeIfPresent(label, (k, v) -> v.add(amount));
            }
        }
        return byWeek.entrySet().stream().map(e -> {
            SalaryTrendVO vo = new SalaryTrendVO();
            vo.setWeekLabel(e.getKey());
            vo.setAmount(e.getValue());
            return vo;
        }).toList();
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
                .eq(WorkWorkhour::getStatPeriod, "DAY")
                .eq(WorkWorkhour::getConfirmStatus, "CONFIRMED"));
    }

    private BigDecimal workhourConfirmedHours() {
        return workhourMapper.selectList(Wrappers.<WorkWorkhour>lambdaQuery()
                        .eq(WorkWorkhour::getStatPeriod, "DAY")
                        .eq(WorkWorkhour::getConfirmStatus, "CONFIRMED"))
                .stream().map(WorkWorkhour::getWorkHours).filter(java.util.Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private long workhourConfirmedOfEmployer(Long employerId) {
        List<Long> empIds = employmentMapper.selectList(Wrappers.<Employment>lambdaQuery()
                        .eq(Employment::getEmployerId, employerId))
                .stream().map(Employment::getId).toList();
        if (empIds.isEmpty()) {
            return 0;
        }
        return workhourMapper.selectCount(Wrappers.<WorkWorkhour>lambdaQuery()
                .eq(WorkWorkhour::getStatPeriod, "DAY")
                .eq(WorkWorkhour::getConfirmStatus, "CONFIRMED")
                .in(WorkWorkhour::getEmploymentId, empIds));
    }

    private long salaryTotalOfStatus(String status) {
        return salaryMapper.selectCount(lambdaQuery(WorkSalarySettlement.class)
                .eq(WorkSalarySettlement::getStatus, status));
    }

    private BigDecimal amountOfPaidSalary() {
        return salaryMapper.selectList(Wrappers.<WorkSalarySettlement>lambdaQuery()
                        .eq(WorkSalarySettlement::getStatus, "PAID"))
                .stream().map(st -> st.getPaidAmount() != null ? st.getPaidAmount()
                        : (st.getNetAmount() == null ? BigDecimal.ZERO : st.getNetAmount()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private BigDecimal paidAmountOfEmployer(Long employerId) {
        return salaryMapper.selectList(Wrappers.<WorkSalarySettlement>lambdaQuery()
                        .eq(WorkSalarySettlement::getEmployerId, employerId)
                        .eq(WorkSalarySettlement::getStatus, "PAID"))
                .stream().map(st -> st.getPaidAmount() != null ? st.getPaidAmount()
                        : (st.getNetAmount() == null ? BigDecimal.ZERO : st.getNetAmount()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private long disputeTotalOfStatus(String status) {
        return disputeMapper.selectCount(lambdaQuery(WorkDispute.class).eq(WorkDispute::getStatus, status));
    }

    private long applicationCountOfActive() {
        return applicationMapper.selectCount(lambdaQuery(Application.class).eq(Application::getStatus, "ACTIVE"));
    }

    private long countBelowScore(EmployerProfileMapper mapper, double threshold) {
        return mapper.selectCount(Wrappers.<EmployerProfile>lambdaQuery()
                .lt(EmployerProfile::getReputationScore, BigDecimal.valueOf(threshold)));
    }

    private long countBelowScore(StudentProfileMapper mapper, double threshold) {
        return mapper.selectCount(Wrappers.<StudentProfile>lambdaQuery()
                .lt(StudentProfile::getReputationScore, BigDecimal.valueOf(threshold)));
    }
}
