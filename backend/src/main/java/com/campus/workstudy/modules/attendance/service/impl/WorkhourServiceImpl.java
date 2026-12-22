package com.campus.workstudy.modules.attendance.service.impl;

import com.campus.workstudy.common.util.PageUtil;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.workstudy.common.exception.BizException;
import com.campus.workstudy.common.result.ResultCode;
import com.campus.workstudy.modules.application.entity.Employment;
import com.campus.workstudy.modules.application.mapper.EmploymentMapper;
import com.campus.workstudy.modules.attendance.dto.WorkhourAppealAuditRequest;
import com.campus.workstudy.modules.attendance.dto.WorkhourAppealRequest;
import com.campus.workstudy.modules.attendance.entity.WorkWorkhour;
import com.campus.workstudy.modules.attendance.entity.WorkWorkhourAppeal;
import com.campus.workstudy.modules.attendance.mapper.WorkWorkhourAppealMapper;
import com.campus.workstudy.modules.attendance.mapper.WorkWorkhourMapper;
import com.campus.workstudy.modules.attendance.service.WorkhourService;
import com.campus.workstudy.modules.attendance.vo.WorkhourAppealVO;
import com.campus.workstudy.modules.attendance.vo.WorkhourVO;
import com.campus.workstudy.modules.auth.entity.EmployerProfile;
import com.campus.workstudy.modules.auth.entity.StudentProfile;
import com.campus.workstudy.modules.auth.mapper.EmployerProfileMapper;
import com.campus.workstudy.modules.auth.mapper.StudentProfileMapper;
import com.campus.workstudy.modules.job.entity.JobPosition;
import com.campus.workstudy.modules.job.mapper.JobPositionMapper;
import com.campus.workstudy.modules.notice.service.MessageService;
import com.campus.workstudy.modules.salary.entity.WorkSalarySettlement;
import com.campus.workstudy.modules.salary.mapper.WorkSalarySettlementMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class WorkhourServiceImpl implements WorkhourService {

    private static final String ROLE_EMPLOYER = "EMPLOYER";
    private static final String ROLE_STUDENT = "STUDENT";
    private static final String PERIOD_DAY = "DAY";
    private static final String PERIOD_WEEK = "WEEK";
    private static final String PERIOD_MONTH = "MONTH";
    private static final String PENDING = "PENDING";
    private static final String CONFIRMED = "CONFIRMED";
    private static final String DISPUTING = "DISPUTING";
    private static final Set<String> PERIODS = Set.of(PERIOD_DAY, PERIOD_WEEK, PERIOD_MONTH);

    private final WorkWorkhourMapper workhourMapper;
    private final WorkWorkhourAppealMapper appealMapper;
    private final WorkSalarySettlementMapper settlementMapper;
    private final EmploymentMapper employmentMapper;
    private final JobPositionMapper jobPositionMapper;
    private final StudentProfileMapper studentProfileMapper;
    private final EmployerProfileMapper employerProfileMapper;
    private final MessageService messageService;

    @Override
    public Page<WorkhourVO> query(Long userId, String userType, String period, LocalDate date,
                                  Long employmentId, String status, Long page, Long size) {
        String periodType = StringUtils.hasText(period) ? period : PERIOD_DAY;
        if (!PERIODS.contains(periodType)) {
            throw new BizException(ResultCode.BAD_REQUEST, "不支持的工时周期: " + periodType);
        }
        LocalDate reference = date == null ? LocalDate.now() : date;
        LocalDate start = periodStart(periodType, reference);
        LocalDate end = periodEnd(periodType, reference);

        Set<Long> empIds = scopeEmploymentIds(userId, userType, employmentId);
        List<WorkWorkhour> dayRows = fetchDayRows(empIds, start, end);

        if (PERIOD_DAY.equals(periodType)) {
            return paginate(dayRows, status, page, size, PERIOD_DAY);
        }
        return paginate(aggregate(dayRows, periodType, start, end), status, page, size, periodType);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void confirm(Long userId, Long workhourId) {
        WorkWorkhour wh = requireWorkhour(workhourId);
        Long employerId = resolveEmployerId(userId);
        Employment employment = employmentMapper.selectById(wh.getEmploymentId());
        if (employment == null || !employment.getEmployerId().equals(employerId)) {
            throw new BizException(ResultCode.FORBIDDEN, "无权确认他人单位的工时", 403);
        }
        // 状态机：仅 PENDING → CONFIRMED，使用条件更新防止并发重复确认/覆盖申诉状态
        int rows = workhourMapper.update(null, new LambdaUpdateWrapper<WorkWorkhour>()
                .eq(WorkWorkhour::getId, wh.getId())
                .eq(WorkWorkhour::getConfirmStatus, PENDING)
                .set(WorkWorkhour::getConfirmStatus, CONFIRMED)
                .set(WorkWorkhour::getConfirmedBy, userId)
                .set(WorkWorkhour::getConfirmTime, LocalDateTime.now()));
        if (rows == 0) {
            throw new BizException(ResultCode.ILLEGAL_STATE, "当前状态不允许确认工时");
        }
        messageService.notifyStudent(wh.getStudentId(), "WORKHOUR", "工时已确认",
                "你在 " + wh.getPeriodStart() + " 的日工时 " + wh.getWorkHours() + "h 已被单位确认。", wh.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int confirmPeriod(Long userId, Long employmentId, LocalDate start, LocalDate end) {
        if (employmentId == null || start == null || end == null || end.isBefore(start)) {
            throw new BizException(ResultCode.BAD_REQUEST, "雇佣记录与日期范围不能为空，且结束日期不能早于开始日期");
        }
        Long employerId = resolveEmployerId(userId);
        Employment employment = employmentMapper.selectById(employmentId);
        if (employment == null || !employment.getEmployerId().equals(employerId)) {
            throw new BizException(ResultCode.FORBIDDEN, "无权确认他人单位的工时", 403);
        }
        LocalDateTime now = LocalDateTime.now();
        int rows = workhourMapper.update(null, new LambdaUpdateWrapper<WorkWorkhour>()
                .eq(WorkWorkhour::getEmploymentId, employmentId)
                .eq(WorkWorkhour::getStatPeriod, PERIOD_DAY)
                .ge(WorkWorkhour::getPeriodStart, start)
                .le(WorkWorkhour::getPeriodEnd, end)
                .eq(WorkWorkhour::getConfirmStatus, PENDING)
                .set(WorkWorkhour::getConfirmStatus, CONFIRMED)
                .set(WorkWorkhour::getConfirmedBy, userId)
                .set(WorkWorkhour::getConfirmTime, now));
        if (rows > 0) {
            messageService.notifyStudent(employment.getStudentId(), "WORKHOUR", "工时已批量确认",
                    "你在 " + start + " 至 " + end + " 期间的 " + rows + " 天日工时已被单位确认。", employmentId);
        }
        return rows;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long appeal(Long userId, Long workhourId, WorkhourAppealRequest request) {
        WorkWorkhour wh = requireWorkhour(workhourId);
        if (!PERIOD_DAY.equals(wh.getStatPeriod())) {
            throw new BizException(ResultCode.BAD_REQUEST, "仅可按日工时记录发起申诉");
        }
        Long studentId = resolveStudentId(userId);
        if (!wh.getStudentId().equals(studentId)) {
            throw new BizException(ResultCode.FORBIDDEN, "无权申诉他人工时", 403);
        }
        WorkWorkhourAppeal exists = appealMapper.selectOne(Wrappers.<WorkWorkhourAppeal>lambdaQuery()
                .eq(WorkWorkhourAppeal::getWorkhourId, workhourId)
                .eq(WorkWorkhourAppeal::getStatus, "PENDING_REVIEW")
                .last("LIMIT 1"));
        if (exists != null) {
            throw new BizException(ResultCode.DATA_CONFLICT, "该工时已有进行中的申诉");
        }
        if (DISPUTING.equals(wh.getConfirmStatus())) {
            throw new BizException(ResultCode.DATA_CONFLICT, "该工时已处于申诉中");
        }
        // 状态机：仅已确认的工时可发起申诉
        if (!CONFIRMED.equals(wh.getConfirmStatus())) {
            throw new BizException(ResultCode.ILLEGAL_STATE, "仅单位已确认的工时可以申诉");
        }
        if (request.getExpectedHours() != null && request.getExpectedHours().signum() < 0) {
            throw new BizException(ResultCode.BAD_REQUEST, "期望工时不能为负");
        }
        if (request.getExpectedHours() != null && request.getExpectedHours().compareTo(new BigDecimal("24")) > 0) {
            throw new BizException(ResultCode.BAD_REQUEST, "单日期望工时不能超过 24 小时");
        }
        WorkWorkhourAppeal appeal = new WorkWorkhourAppeal();
        appeal.setWorkhourId(workhourId);
        appeal.setStudentId(studentId);
        appeal.setReason(request.getReason());
        appeal.setExpectedHours(request.getExpectedHours());
        appeal.setStatus("PENDING_REVIEW");
        appealMapper.insert(appeal);

        int rows = workhourMapper.update(null, new LambdaUpdateWrapper<WorkWorkhour>()
                .eq(WorkWorkhour::getId, wh.getId())
                .eq(WorkWorkhour::getConfirmStatus, CONFIRMED)
                .set(WorkWorkhour::getConfirmStatus, DISPUTING));
        if (rows == 0) {
            throw new BizException(ResultCode.DATA_CONFLICT, "工时状态已变化，请刷新后重试");
        }
        messageService.notifyAdmins("WORKHOUR_APPEAL", "新的工时申诉待审核",
                "学生对 " + wh.getPeriodStart() + " 的日工时提出申诉，请及时处理。", appeal.getId());
        return appeal.getId();
    }

    @Override
    public Page<WorkhourAppealVO> pageAppeals(Long userId, String userType, String status, Long page, Long size) {
        var wrapper = Wrappers.<WorkWorkhourAppeal>lambdaQuery();
        if (ROLE_STUDENT.equals(userType)) {
            wrapper.eq(WorkWorkhourAppeal::getStudentId, resolveStudentId(userId));
        } else if (ROLE_EMPLOYER.equals(userType)) {
            Set<Long> empIds = employmentIdsOfEmployer(resolveEmployerId(userId));
            if (empIds.isEmpty()) {
                wrapper.eq(WorkWorkhourAppeal::getId, -1L);
            } else {
                List<Long> whIds = workhourMapper.selectList(Wrappers.<WorkWorkhour>lambdaQuery()
                                .in(WorkWorkhour::getEmploymentId, empIds))
                        .stream().map(WorkWorkhour::getId).toList();
                if (whIds.isEmpty()) {
                    wrapper.eq(WorkWorkhourAppeal::getId, -1L);
                } else {
                    wrapper.in(WorkWorkhourAppeal::getWorkhourId, whIds);
                }
            }
        }
        wrapper.eq(StringUtils.hasText(status), WorkWorkhourAppeal::getStatus, status)
                .orderByDesc(WorkWorkhourAppeal::getId);
        Page<WorkWorkhourAppeal> paged = appealMapper.selectPage(PageUtil.of(page, size), wrapper);
        List<WorkhourAppealVO> records = toAppealVOList(paged.getRecords());
        Page<WorkhourAppealVO> voPage = new Page<>(paged.getCurrent(), paged.getSize(), paged.getTotal());
        voPage.setRecords(records);
        return voPage;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void auditAppeal(Long userId, Long appealId, WorkhourAppealAuditRequest request) {
        WorkWorkhourAppeal appeal = appealMapper.selectById(appealId);
        if (appeal == null) {
            throw new BizException(ResultCode.NOT_FOUND, "申诉不存在");
        }
        if (!"PENDING_REVIEW".equals(appeal.getStatus())) {
            throw new BizException(ResultCode.ILLEGAL_STATE, "申诉已处理");
        }
        WorkWorkhour wh = workhourMapper.selectById(appeal.getWorkhourId());
        // 申诉成立会修改工时并回到待确认；若该日已被不可编辑的结算单覆盖（已提交/审核/发放），
        // 修改后的工时无法进入结算（周期重叠校验拦截），故明确拦截并指引走工资申诉差额通道
        if (Boolean.TRUE.equals(request.getApproved()) && wh != null) {
            List<WorkSalarySettlement> covered = settlementMapper.selectList(Wrappers.<WorkSalarySettlement>lambdaQuery()
                    .eq(WorkSalarySettlement::getEmploymentId, wh.getEmploymentId())
                    .le(WorkSalarySettlement::getPeriodStart, wh.getPeriodEnd())
                    .ge(WorkSalarySettlement::getPeriodEnd, wh.getPeriodStart())
                    .ne(WorkSalarySettlement::getStatus, "PENDING_SUBMIT"));
            if (!covered.isEmpty()) {
                throw new BizException(ResultCode.ILLEGAL_STATE,
                        "该日工时已被结算单覆盖（已进入审核/发放流程），无法通过工时申诉修正；"
                                + "请由学生在工资页对该结算单发起工资申诉，审核通过后按差额重新结算");
            }
        }
        // 条件更新，防止重复审核
        String nextStatus = Boolean.TRUE.equals(request.getApproved()) ? "APPROVED" : "REJECTED";
        int rows = appealMapper.update(null, new LambdaUpdateWrapper<WorkWorkhourAppeal>()
                .eq(WorkWorkhourAppeal::getId, appeal.getId())
                .eq(WorkWorkhourAppeal::getStatus, "PENDING_REVIEW")
                .set(WorkWorkhourAppeal::getStatus, nextStatus)
                .set(WorkWorkhourAppeal::getAdminRemark, request.getAdminRemark()));
        if (rows == 0) {
            throw new BizException(ResultCode.ILLEGAL_STATE, "申诉已处理");
        }

        if (wh != null) {
            // 申诉处理完毕回到待确认：同意则按期望工时修正，驳回则维持原工时由单位重新确认
            LambdaUpdateWrapper<WorkWorkhour> update = new LambdaUpdateWrapper<WorkWorkhour>()
                    .eq(WorkWorkhour::getId, wh.getId())
                    .eq(WorkWorkhour::getConfirmStatus, DISPUTING)
                    .set(WorkWorkhour::getConfirmStatus, PENDING)
                    .set(WorkWorkhour::getConfirmedBy, null)
                    .set(WorkWorkhour::getConfirmTime, null);
            if (Boolean.TRUE.equals(request.getApproved()) && appeal.getExpectedHours() != null) {
                update.set(WorkWorkhour::getWorkHours, appeal.getExpectedHours());
            }
            workhourMapper.update(null, update);
        }
        messageService.notifyStudent(appeal.getStudentId(), "WORKHOUR_APPEAL",
                "工时申诉已处理",
                Boolean.TRUE.equals(request.getApproved()) ? "你的工时申诉已通过，工时已修正，请等待单位重新确认。" : "你的工时申诉未通过，维持原工时，由单位重新确认。",
                appeal.getId());
        if (wh != null) {
            Employment emp = employmentMapper.selectById(wh.getEmploymentId());
            if (emp != null) {
                messageService.notifyEmployer(emp.getEmployerId(), "WORKHOUR_APPEAL", "工时申诉已处理，请重新确认",
                        "学生 " + wh.getPeriodStart() + " 的工时申诉已处理，记录已回到待确认状态，请重新确认工时。", wh.getId());
            }
        }
    }

    // ===================== 内部方法 =====================

    private LocalDate periodStart(String period, LocalDate date) {
        if (PERIOD_WEEK.equals(period)) {
            return date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        }
        if (PERIOD_MONTH.equals(period)) {
            return date.withDayOfMonth(1);
        }
        return date;
    }

    private LocalDate periodEnd(String period, LocalDate date) {
        if (PERIOD_WEEK.equals(period)) {
            return date.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY));
        }
        if (PERIOD_MONTH.equals(period)) {
            return date.with(TemporalAdjusters.lastDayOfMonth());
        }
        return date;
    }

    private Set<Long> scopeEmploymentIds(Long userId, String userType, Long employmentId) {
        Set<Long> empIds;
        if (ROLE_STUDENT.equals(userType)) {
            empIds = employmentIdsOfStudent(resolveStudentId(userId));
        } else if (ROLE_EMPLOYER.equals(userType)) {
            empIds = employmentIdsOfEmployer(resolveEmployerId(userId));
        } else {
            empIds = null; // 管理员全量
        }
        if (employmentId != null && empIds != null && !empIds.contains(employmentId)) {
            throw new BizException(ResultCode.FORBIDDEN, "无权查看该雇佣记录的工时", 403);
        }
        if (employmentId != null) {
            // 指定雇佣记录时收窄为单值（管理员亦可按任意雇佣筛选）
            return Set.of(employmentId);
        }
        return empIds;
    }

    private List<WorkWorkhour> fetchDayRows(Set<Long> empIds, LocalDate start, LocalDate end) {
        var wrapper = Wrappers.<WorkWorkhour>lambdaQuery()
                .eq(WorkWorkhour::getStatPeriod, PERIOD_DAY)
                .ge(WorkWorkhour::getPeriodStart, start)
                .le(WorkWorkhour::getPeriodEnd, end);
        if (empIds != null) {
            if (empIds.isEmpty()) {
                return List.of();
            }
            wrapper.in(WorkWorkhour::getEmploymentId, empIds);
        }
        wrapper.orderByDesc(WorkWorkhour::getPeriodStart)
                .orderByDesc(WorkWorkhour::getEmploymentId)
                .orderByDesc(WorkWorkhour::getId);
        return workhourMapper.selectList(wrapper);
    }

    private List<WorkWorkhour> aggregate(List<WorkWorkhour> dayRows, String period, LocalDate start, LocalDate end) {
        Map<Long, List<WorkWorkhour>> grouped = dayRows.stream()
                .collect(Collectors.groupingBy(WorkWorkhour::getEmploymentId));
        List<WorkWorkhour> result = new ArrayList<>();
        for (Map.Entry<Long, List<WorkWorkhour>> entry : grouped.entrySet()) {
            List<WorkWorkhour> rows = entry.getValue();
            WorkWorkhour agg = new WorkWorkhour();
            // 聚合行不对应单条日工时记录，id 置空，避免前端误用首日 id 确认/申诉
            agg.setId(null);
            agg.setEmploymentId(entry.getKey());
            agg.setStudentId(rows.get(0).getStudentId());
            agg.setStatPeriod(period);
            agg.setPeriodStart(start);
            agg.setPeriodEnd(end);
            agg.setWorkHours(rows.stream().map(WorkWorkhour::getWorkHours)
                    .reduce(BigDecimal.ZERO, BigDecimal::add));
            if (rows.stream().anyMatch(r -> DISPUTING.equals(r.getConfirmStatus()))) {
                agg.setConfirmStatus(DISPUTING);
            } else if (rows.stream().allMatch(r -> CONFIRMED.equals(r.getConfirmStatus()))) {
                agg.setConfirmStatus(CONFIRMED);
            } else {
                agg.setConfirmStatus(PENDING);
            }
            result.add(agg);
        }
        result.sort((a, b) -> {
            int byStart = b.getPeriodStart().compareTo(a.getPeriodStart());
            if (byStart != 0) {
                return byStart;
            }
            return Long.compare(a.getEmploymentId(), b.getEmploymentId());
        });
        return result;
    }

    private Page<WorkhourVO> paginate(List<WorkWorkhour> rows, String status,
                                          Long page, Long size, String period) {
        List<WorkWorkhour> filtered = rows;
        if (StringUtils.hasText(status)) {
            filtered = rows.stream().filter(r -> status.equals(r.getConfirmStatus())).toList();
        }
        int total = filtered.size();
        int pageIndex = Math.max(1, page.intValue());
        int pageSize = (int) Math.min(100L, Math.max(1, size == null ? 10 : size.intValue()));
        int from = (pageIndex - 1) * pageSize;
        int to = Math.min(total, from + pageSize);
        List<WorkWorkhour> sub = from >= total ? List.of() : filtered.subList(from, to);
        List<WorkhourVO> records = toVOList(sub, period);
        Page<WorkhourVO> voPage = new Page<>(pageIndex, pageSize, total);
        voPage.setRecords(records);
        return voPage;
    }

    private List<WorkhourVO> toVOList(List<WorkWorkhour> rows, String period) {
        if (rows.isEmpty()) {
            return List.of();
        }
        Set<Long> empIds = rows.stream().map(WorkWorkhour::getEmploymentId).collect(Collectors.toSet());
        Map<Long, Employment> empMap = employmentMapper.selectBatchIds(empIds).stream()
                .collect(Collectors.toMap(Employment::getId, e -> e));
        Set<Long> jobIds = empMap.values().stream().map(Employment::getJobId).collect(Collectors.toSet());
        Map<Long, JobPosition> jobMap = jobIds.isEmpty() ? Map.of()
                : jobPositionMapper.selectBatchIds(jobIds).stream()
                        .collect(Collectors.toMap(JobPosition::getId, j -> j));
        Set<Long> employerIds = empMap.values().stream().map(Employment::getEmployerId).collect(Collectors.toSet());
        Map<Long, String> unitNames = employerIds.isEmpty() ? Map.of()
                : employerProfileMapper.selectBatchIds(employerIds).stream()
                        .collect(Collectors.toMap(EmployerProfile::getId, EmployerProfile::getUnitName, (a, b) -> a));
        Set<Long> studentIds = rows.stream().map(WorkWorkhour::getStudentId).collect(Collectors.toSet());
        Map<Long, String> studentNames = studentIds.isEmpty() ? Map.of()
                : studentProfileMapper.selectBatchIds(studentIds).stream()
                        .collect(Collectors.toMap(StudentProfile::getId, StudentProfile::getName, (a, b) -> a));
        return rows.stream().map(r -> {
            WorkhourVO vo = new WorkhourVO();
            vo.setId(r.getId());
            vo.setEmploymentId(r.getEmploymentId());
            vo.setStudentId(r.getStudentId());
            vo.setStudentName(studentNames.get(r.getStudentId()));
            vo.setStatPeriod(period);
            vo.setPeriodStart(r.getPeriodStart());
            vo.setPeriodEnd(r.getPeriodEnd());
            vo.setWorkHours(r.getWorkHours());
            vo.setConfirmStatus(r.getConfirmStatus());
            vo.setConfirmedBy(r.getConfirmedBy());
            vo.setConfirmTime(r.getConfirmTime());
            Employment employment = empMap.get(r.getEmploymentId());
            if (employment != null) {
                vo.setUnitPrice(employment.getSalaryStandard());
                vo.setUnitName(unitNames.get(employment.getEmployerId()));
                JobPosition job = jobMap.get(employment.getJobId());
                if (job != null) {
                    vo.setJobName(job.getJobName());
                    vo.setSettlementType(job.getSettlementType());
                    BigDecimal price = employment.getSalaryStandard() == null ? BigDecimal.ZERO : employment.getSalaryStandard();
                    if ("PER_SHIFT".equals(job.getSettlementType())) {
                        // 班次数按周期内「有工时的天数」从库中计次（周/月聚合行在内存中仅一行，不能按行数计），
                        // 与结算单 shiftCount 口径一致，避免同周多班预估恒为单班价
                        Long shifts = workhourMapper.selectCount(Wrappers.<WorkWorkhour>lambdaQuery()
                                .eq(WorkWorkhour::getEmploymentId, r.getEmploymentId())
                                .eq(WorkWorkhour::getStatPeriod, PERIOD_DAY)
                                .ge(WorkWorkhour::getPeriodStart, r.getPeriodStart())
                                .le(WorkWorkhour::getPeriodEnd, r.getPeriodEnd())
                                .gt(WorkWorkhour::getWorkHours, BigDecimal.ZERO));
                        long count = shifts == null ? 0 : shifts;
                        vo.setEstimatedAmount(price.multiply(BigDecimal.valueOf(Math.max(1, count))).setScale(2, java.math.RoundingMode.HALF_UP));
                    } else {
                        BigDecimal hours = r.getWorkHours() == null ? BigDecimal.ZERO : r.getWorkHours();
                        vo.setEstimatedAmount(price.multiply(hours).setScale(2, java.math.RoundingMode.HALF_UP));
                    }
                }
            }
            return vo;
        }).toList();
    }

    private List<WorkhourAppealVO> toAppealVOList(List<WorkWorkhourAppeal> appeals) {
        if (appeals.isEmpty()) {
            return List.of();
        }
        Set<Long> workhourIds = appeals.stream().map(WorkWorkhourAppeal::getWorkhourId).collect(Collectors.toSet());
        Map<Long, WorkWorkhour> whMap = workhourMapper.selectBatchIds(workhourIds).stream()
                .collect(Collectors.toMap(WorkWorkhour::getId, w -> w));
        Set<Long> empIds = whMap.values().stream().map(WorkWorkhour::getEmploymentId).collect(Collectors.toSet());
        Map<Long, Employment> empMap = empIds.isEmpty() ? Map.of()
                : employmentMapper.selectBatchIds(empIds).stream()
                        .collect(Collectors.toMap(Employment::getId, e -> e));
        Set<Long> jobIds = empMap.values().stream().map(Employment::getJobId).collect(Collectors.toSet());
        Map<Long, JobPosition> jobMap = jobIds.isEmpty() ? Map.of()
                : jobPositionMapper.selectBatchIds(jobIds).stream()
                        .collect(Collectors.toMap(JobPosition::getId, j -> j));
        Set<Long> employerIds = empMap.values().stream().map(Employment::getEmployerId).collect(Collectors.toSet());
        Map<Long, String> unitNames = employerIds.isEmpty() ? Map.of()
                : employerProfileMapper.selectBatchIds(employerIds).stream()
                        .collect(Collectors.toMap(EmployerProfile::getId, EmployerProfile::getUnitName, (a, b) -> a));
        Set<Long> studentIds = appeals.stream().map(WorkWorkhourAppeal::getStudentId).collect(Collectors.toSet());
        Map<Long, String> studentNames = studentIds.isEmpty() ? Map.of()
                : studentProfileMapper.selectBatchIds(studentIds).stream()
                        .collect(Collectors.toMap(StudentProfile::getId, StudentProfile::getName, (a, b) -> a));
        return appeals.stream().map(a -> {
            WorkhourAppealVO vo = new WorkhourAppealVO();
            vo.setId(a.getId());
            vo.setWorkhourId(a.getWorkhourId());
            vo.setStudentId(a.getStudentId());
            vo.setStudentName(studentNames.get(a.getStudentId()));
            vo.setReason(a.getReason());
            vo.setExpectedHours(a.getExpectedHours());
            vo.setStatus(a.getStatus());
            vo.setAdminRemark(a.getAdminRemark());
            vo.setCreateTime(a.getCreateTime());
            WorkWorkhour wh = whMap.get(a.getWorkhourId());
            if (wh != null) {
                vo.setPeriodStart(wh.getPeriodStart());
                vo.setPeriodEnd(wh.getPeriodEnd());
                Employment employment = empMap.get(wh.getEmploymentId());
                if (employment != null) {
                    vo.setUnitName(unitNames.get(employment.getEmployerId()));
                    JobPosition job = jobMap.get(employment.getJobId());
                    if (job != null) {
                        vo.setJobName(job.getJobName());
                    }
                }
            }
            return vo;
        }).toList();
    }

    private WorkWorkhour requireWorkhour(Long workhourId) {
        WorkWorkhour wh = workhourMapper.selectById(workhourId);
        if (wh == null) {
            throw new BizException(ResultCode.NOT_FOUND, "工时记录不存在");
        }
        return wh;
    }

    private Set<Long> employmentIdsOfStudent(Long studentId) {
        return employmentMapper.selectList(Wrappers.<Employment>lambdaQuery()
                        .eq(Employment::getStudentId, studentId))
                .stream().map(Employment::getId).collect(Collectors.toSet());
    }

    private Set<Long> employmentIdsOfEmployer(Long employerId) {
        return employmentMapper.selectList(Wrappers.<Employment>lambdaQuery()
                        .eq(Employment::getEmployerId, employerId))
                .stream().map(Employment::getId).collect(Collectors.toSet());
    }

    private Long resolveStudentId(Long userId) {
        StudentProfile profile = studentProfileMapper.selectOne(
                Wrappers.<StudentProfile>lambdaQuery().eq(StudentProfile::getUserId, userId));
        if (profile == null) {
            throw new BizException(ResultCode.NOT_FOUND, "学生档案不存在");
        }
        return profile.getId();
    }

    private Long resolveEmployerId(Long userId) {
        EmployerProfile profile = employerProfileMapper.selectOne(
                Wrappers.<EmployerProfile>lambdaQuery().eq(EmployerProfile::getUserId, userId));
        if (profile == null) {
            throw new BizException(ResultCode.NOT_FOUND, "单位档案不存在");
        }
        return profile.getId();
    }
}