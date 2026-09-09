package com.campus.workstudy.modules.salary.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.workstudy.common.exception.BizException;
import com.campus.workstudy.common.result.ResultCode;
import com.campus.workstudy.modules.application.entity.Employment;
import com.campus.workstudy.modules.application.mapper.EmploymentMapper;
import com.campus.workstudy.modules.attendance.entity.WorkWorkhour;
import com.campus.workstudy.modules.attendance.mapper.WorkWorkhourMapper;
import com.campus.workstudy.modules.auth.entity.EmployerProfile;
import com.campus.workstudy.modules.auth.entity.StudentProfile;
import com.campus.workstudy.modules.auth.mapper.EmployerProfileMapper;
import com.campus.workstudy.modules.auth.mapper.StudentProfileMapper;
import com.campus.workstudy.modules.job.entity.JobPosition;
import com.campus.workstudy.modules.job.mapper.JobPositionMapper;
import com.campus.workstudy.modules.notice.service.MessageService;
import com.campus.workstudy.modules.salary.dto.SalaryAppealAuditRequest;
import com.campus.workstudy.modules.salary.dto.SalaryAppealRequest;
import com.campus.workstudy.modules.salary.dto.SalaryAuditRequest;
import com.campus.workstudy.modules.salary.dto.SalaryCreateRequest;
import com.campus.workstudy.modules.salary.dto.SalaryPayRequest;
import com.campus.workstudy.modules.salary.entity.WorkSalaryAppeal;
import com.campus.workstudy.modules.salary.entity.WorkSalarySettlement;
import com.campus.workstudy.modules.salary.mapper.WorkSalaryAppealMapper;
import com.campus.workstudy.modules.salary.mapper.WorkSalarySettlementMapper;
import com.campus.workstudy.modules.salary.service.SalaryService;
import com.campus.workstudy.modules.salary.vo.SalaryAppealVO;
import com.campus.workstudy.modules.salary.vo.SalarySettlementVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SalaryServiceImpl implements SalaryService {

    private static final String ROLE_STUDENT = "STUDENT";
    private static final String ROLE_EMPLOYER = "EMPLOYER";
    private static final String ROLE_ADMIN = "ADMIN";

    private static final String STATUS_SUBMIT = "PENDING_SUBMIT";
    private static final String STATUS_ADMIN_REVIEW = "PENDING_ADMIN_REVIEW";
    private static final String STATUS_APPROVED = "APPROVED";
    private static final String STATUS_PAID = "PAID";
    private static final String STATUS_DISPUTING = "DISPUTING";

    private static final String CONFIRM_UNCONFIRMED = "UNCONFIRMED";
    private static final String CONFIRM_CONFIRMED = "CONFIRMED";

    private static final String APPEAL_PENDING = "PENDING_REVIEW";

    private final WorkSalarySettlementMapper settlementMapper;
    private final WorkSalaryAppealMapper appealMapper;
    private final WorkWorkhourMapper workhourMapper;
    private final EmploymentMapper employmentMapper;
    private final JobPositionMapper jobPositionMapper;
    private final StudentProfileMapper studentProfileMapper;
    private final EmployerProfileMapper employerProfileMapper;
    private final MessageService messageService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(Long userId, SalaryCreateRequest request) {
        if (request.getPeriodStart() == null || request.getPeriodEnd() == null
                || request.getPeriodEnd().isBefore(request.getPeriodStart())) {
            throw new BizException(ResultCode.BAD_REQUEST, "结算周期不合法");
        }
        Long employerId = resolveEmployerId(userId);
        Employment employment = employmentMapper.selectById(request.getEmploymentId());
        if (employment == null || !employerId.equals(employment.getEmployerId())) {
            throw new BizException(ResultCode.NOT_FOUND, "雇佣记录不存在", 404);
        }

        // 与该周期重叠的同类结算单判断：周期完全相同的单不可重复生成（提交前可多次修改）
        WorkSalarySettlement exists = settlementMapper.selectOne(Wrappers.<WorkSalarySettlement>lambdaQuery()
                .eq(WorkSalarySettlement::getEmploymentId, request.getEmploymentId())
                .eq(WorkSalarySettlement::getPeriodStart, request.getPeriodStart())
                .eq(WorkSalarySettlement::getPeriodEnd, request.getPeriodEnd())
                .last("LIMIT 1"));
        if (exists != null) {
            throw new BizException(ResultCode.DATA_CONFLICT, "该雇佣在此周期的结算单已存在");
        }

        BigDecimal workHours = confirmedHours(request.getEmploymentId(), request.getPeriodStart(), request.getPeriodEnd());
        BigDecimal unitPrice = employment.getSalaryStandard();
        BigDecimal gross = workHours.multiply(unitPrice).setScale(2, RoundingMode.HALF_UP);
        BigDecimal deduction = request.getDeductionAmount() == null ? BigDecimal.ZERO
                : request.getDeductionAmount().setScale(2, RoundingMode.HALF_UP);
        BigDecimal net = gross.subtract(deduction).setScale(2, RoundingMode.HALF_UP);

        WorkSalarySettlement st = new WorkSalarySettlement();
        st.setEmploymentId(employment.getId());
        st.setStudentId(employment.getStudentId());
        st.setEmployerId(employerId);
        st.setPeriodStart(request.getPeriodStart());
        st.setPeriodEnd(request.getPeriodEnd());
        st.setWorkHours(workHours);
        st.setUnitPrice(unitPrice);
        st.setGrossAmount(gross);
        st.setDeductionAmount(deduction);
        st.setNetAmount(net);
        st.setDeductionDetail(StringUtils.hasText(request.getDeductionDetail()) ? request.getDeductionDetail() : "无");
        st.setStatus(STATUS_SUBMIT);
        st.setConfirmStatus(CONFIRM_UNCONFIRMED);
        settlementMapper.insert(st);
        return st.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void submit(Long userId, Long settlementId) {
        Long employerId = resolveEmployerId(userId);
        WorkSalarySettlement st = requireSettlement(settlementId);
        if (!employerId.equals(st.getEmployerId())) {
            throw new BizException(ResultCode.FORBIDDEN, "无权操作他人结算单", 403);
        }
        if (!STATUS_SUBMIT.equals(st.getStatus())) {
            throw new BizException(ResultCode.ILLEGAL_STATE, "仅待提交状态的结算单可提交");
        }
        st.setStatus(STATUS_ADMIN_REVIEW);
        settlementMapper.updateById(st);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void audit(Long userId, Long settlementId, SalaryAuditRequest request) {
        WorkSalarySettlement st = requireSettlement(settlementId);
        if (!STATUS_ADMIN_REVIEW.equals(st.getStatus())) {
            throw new BizException(ResultCode.ILLEGAL_STATE, "仅待管理员审核状态的结算单可审核");
        }
        if (Boolean.TRUE.equals(request.getApproved())) {
            st.setStatus(STATUS_APPROVED);
        } else {
            st.setStatus(STATUS_SUBMIT);
        }
        st.setAuditTime(LocalDateTime.now());
        settlementMapper.updateById(st);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void pay(Long userId, Long settlementId, SalaryPayRequest request) {
        WorkSalarySettlement st = requireSettlement(settlementId);
        if (!STATUS_APPROVED.equals(st.getStatus())) {
            throw new BizException(ResultCode.ILLEGAL_STATE, "仅已审核待发放的结算单可发放");
        }
        st.setVoucherId(request.getVoucherId());
        st.setStatus(STATUS_PAID);
        settlementMapper.updateById(st);
        String jobName = jobNameOf(st);
        messageService.notifyStudent(st.getStudentId(), "SALARY",
                "工资已发放", "《" + jobName + "》工资 ¥" + st.getNetAmount() + " 已发放，请确认收款。", st.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void confirm(Long userId, Long settlementId) {
        Long studentId = resolveStudentId(userId);
        WorkSalarySettlement st = requireSettlement(settlementId);
        if (!studentId.equals(st.getStudentId())) {
            throw new BizException(ResultCode.FORBIDDEN, "无权确认他人工资", 403);
        }
        if (CONFIRM_CONFIRMED.equals(st.getConfirmStatus())) {
            throw new BizException(ResultCode.DATA_CONFLICT, "已确认，无需重复操作");
        }
        st.setConfirmStatus(CONFIRM_CONFIRMED);
        settlementMapper.updateById(st);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long appeal(Long userId, Long settlementId, SalaryAppealRequest request) {
        Long studentId = resolveStudentId(userId);
        WorkSalarySettlement st = requireSettlement(settlementId);
        if (!studentId.equals(st.getStudentId())) {
            throw new BizException(ResultCode.FORBIDDEN, "无权申诉他人工资", 403);
        }
        WorkSalaryAppeal exists = appealMapper.selectOne(Wrappers.<WorkSalaryAppeal>lambdaQuery()
                .eq(WorkSalaryAppeal::getSettlementId, settlementId)
                .eq(WorkSalaryAppeal::getStatus, APPEAL_PENDING)
                .last("LIMIT 1"));
        if (exists != null) {
            throw new BizException(ResultCode.DATA_CONFLICT, "该结算单已有进行中的申诉");
        }
        if (STATUS_DISPUTING.equals(st.getStatus())) {
            throw new BizException(ResultCode.DATA_CONFLICT, "该结算单已处于申诉中");
        }
        if (!STATUS_APPROVED.equals(st.getStatus()) && !STATUS_PAID.equals(st.getStatus())) {
            throw new BizException(ResultCode.ILLEGAL_STATE, "仅已审核或已发放的工资可申诉");
        }
        WorkSalaryAppeal appeal = new WorkSalaryAppeal();
        appeal.setSettlementId(settlementId);
        appeal.setStudentId(studentId);
        appeal.setAppealType(request.getAppealType());
        appeal.setReason(request.getReason());
        appeal.setStatus(APPEAL_PENDING);
        appealMapper.insert(appeal);

        st.setStatus(STATUS_DISPUTING);
        settlementMapper.updateById(st);
        return appeal.getId();
    }

    @Override
    public Page<SalarySettlementVO> page(Long userId, String userType, String status,
                                         LocalDate start, LocalDate end, Long page, Long size) {
        var wrapper = Wrappers.<WorkSalarySettlement>lambdaQuery();
        applyScope(wrapper, userId, userType);
        wrapper.ge(start != null, WorkSalarySettlement::getPeriodStart, start)
                .le(end != null, WorkSalarySettlement::getPeriodEnd, end)
                .like(StringUtils.hasText(status), WorkSalarySettlement::getStatus, status)
                .orderByDesc(WorkSalarySettlement::getId);
        Page<WorkSalarySettlement> paged = settlementMapper.selectPage(new Page<>(page, size), wrapper);
        List<SalarySettlementVO> records = toVOList(paged.getRecords());
        Page<SalarySettlementVO> voPage = new Page<>(paged.getCurrent(), paged.getSize(), paged.getTotal());
        voPage.setRecords(records);
        return voPage;
    }

    @Override
    public Page<SalaryAppealVO> pageAppeals(Long userId, String userType, String status, Long page, Long size) {
        var wrapper = Wrappers.<WorkSalaryAppeal>lambdaQuery();
        if (ROLE_STUDENT.equals(userType)) {
            wrapper.eq(WorkSalaryAppeal::getStudentId, resolveStudentId(userId));
        } else if (ROLE_EMPLOYER.equals(userType)) {
            wrapper.eq(WorkSalaryAppeal::getId, -1L);
        }
        wrapper.eq(StringUtils.hasText(status), WorkSalaryAppeal::getStatus, status)
                .orderByDesc(WorkSalaryAppeal::getId);
        Page<WorkSalaryAppeal> paged = appealMapper.selectPage(new Page<>(page, size), wrapper);
        List<SalaryAppealVO> records = toAppealVOList(paged.getRecords());
        Page<SalaryAppealVO> voPage = new Page<>(paged.getCurrent(), paged.getSize(), paged.getTotal());
        voPage.setRecords(records);
        return voPage;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void auditAppeal(Long userId, Long appealId, SalaryAppealAuditRequest request) {
        WorkSalaryAppeal appeal = appealMapper.selectById(appealId);
        if (appeal == null) {
            throw new BizException(ResultCode.NOT_FOUND, "申诉不存在");
        }
        if (!APPEAL_PENDING.equals(appeal.getStatus())) {
            throw new BizException(ResultCode.ILLEGAL_STATE, "申诉已处理");
        }
        WorkSalaryAppeal update = new WorkSalaryAppeal();
        update.setId(appeal.getId());
        update.setStatus(Boolean.TRUE.equals(request.getApproved()) ? "APPROVED" : "REJECTED");
        update.setAdminRemark(request.getAdminRemark());
        appealMapper.updateById(update);

        WorkSalarySettlement st = settlementMapper.selectById(appeal.getSettlementId());
        if (st != null) {
            // 申诉不成立回原状态；成立回待管理员审核重新核算
            st.setStatus(Boolean.TRUE.equals(request.getApproved()) ? STATUS_ADMIN_REVIEW
                    : (STATUS_PAID.equals(st.getStatus()) ? STATUS_PAID : STATUS_APPROVED));
            settlementMapper.updateById(st);
        }
    }

    // ===================== 内部方法 =====================

    private BigDecimal confirmedHours(Long employmentId, LocalDate start, LocalDate end) {
        List<WorkWorkhour> rows = workhourMapper.selectList(Wrappers.<WorkWorkhour>lambdaQuery()
                .eq(WorkWorkhour::getEmploymentId, employmentId)
                .eq(WorkWorkhour::getConfirmStatus, "CONFIRMED")
                .ge(WorkWorkhour::getPeriodStart, start)
                .le(WorkWorkhour::getPeriodEnd, end));
        if (rows.isEmpty()) {
            return BigDecimal.ZERO;
        }
        // 已提交过的结算单视为已结算，其覆盖的工时不再重复计入新结算
        List<WorkSalarySettlement> settled = settlementMapper.selectList(
                Wrappers.<WorkSalarySettlement>lambdaQuery()
                        .eq(WorkSalarySettlement::getEmploymentId, employmentId)
                        .ne(WorkSalarySettlement::getStatus, STATUS_SUBMIT));
        return rows.stream()
                .filter(w -> settled.stream().noneMatch(s -> covered(w, s)))
                .map(WorkWorkhour::getWorkHours)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private boolean covered(WorkWorkhour workhour, WorkSalarySettlement settlement) {
        return !workhour.getPeriodStart().isBefore(settlement.getPeriodStart())
                && !workhour.getPeriodEnd().isAfter(settlement.getPeriodEnd());
    }

    private void applyScope(com.baomidou.mybatisplus.core.conditions.Wrapper<WorkSalarySettlement> wrapper,
                            Long userId, String userType) {
        var lw = (com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<WorkSalarySettlement>) wrapper;
        if (ROLE_STUDENT.equals(userType)) {
            lw.eq(WorkSalarySettlement::getStudentId, resolveStudentId(userId));
        } else if (ROLE_EMPLOYER.equals(userType)) {
            lw.eq(WorkSalarySettlement::getEmployerId, resolveEmployerId(userId));
        }
    }

    private WorkSalarySettlement requireSettlement(Long id) {
        WorkSalarySettlement st = settlementMapper.selectById(id);
        if (st == null) {
            throw new BizException(ResultCode.NOT_FOUND, "结算单不存在");
        }
        return st;
    }

    private String jobNameOf(WorkSalarySettlement st) {
        Employment emp = employmentMapper.selectById(st.getEmploymentId());
        if (emp == null) {
            return "岗位";
        }
        JobPosition job = jobPositionMapper.selectById(emp.getJobId());
        return job == null ? "岗位" : job.getJobName();
    }

    private List<SalarySettlementVO> toVOList(List<WorkSalarySettlement> settlements) {
        if (settlements.isEmpty()) {
            return List.of();
        }
        Set<Long> empIds = settlements.stream().map(WorkSalarySettlement::getEmploymentId).collect(Collectors.toSet());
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
        Set<Long> studentIds = settlements.stream().map(WorkSalarySettlement::getStudentId).collect(Collectors.toSet());
        Map<Long, String> studentNames = studentIds.isEmpty() ? Map.of()
                : studentProfileMapper.selectBatchIds(studentIds).stream()
                        .collect(Collectors.toMap(StudentProfile::getId, StudentProfile::getName, (a, b) -> a));
        return settlements.stream().map(s -> {
            SalarySettlementVO vo = new SalarySettlementVO();
            vo.setId(s.getId());
            vo.setEmploymentId(s.getEmploymentId());
            vo.setStudentId(s.getStudentId());
            vo.setStudentName(studentNames.get(s.getStudentId()));
            vo.setEmployerId(s.getEmployerId());
            vo.setUnitName(unitNames.get(s.getEmployerId()));
            Employment emp = empMap.get(s.getEmploymentId());
            if (emp != null) {
                JobPosition job = jobMap.get(emp.getJobId());
                if (job != null) {
                    vo.setJobName(job.getJobName());
                }
            }
            vo.setPeriodStart(s.getPeriodStart());
            vo.setPeriodEnd(s.getPeriodEnd());
            vo.setWorkHours(s.getWorkHours());
            vo.setUnitPrice(s.getUnitPrice());
            vo.setGrossAmount(s.getGrossAmount());
            vo.setDeductionAmount(s.getDeductionAmount());
            vo.setNetAmount(s.getNetAmount());
            vo.setDeductionDetail(s.getDeductionDetail());
            vo.setStatus(s.getStatus());
            vo.setVoucherId(s.getVoucherId());
            vo.setConfirmStatus(s.getConfirmStatus());
            vo.setAuditTime(s.getAuditTime());
            vo.setCreateTime(s.getCreateTime());
            return vo;
        }).toList();
    }

    private List<SalaryAppealVO> toAppealVOList(List<WorkSalaryAppeal> appeals) {
        if (appeals.isEmpty()) {
            return List.of();
        }
        Set<Long> settlementIds = appeals.stream().map(WorkSalaryAppeal::getSettlementId).collect(Collectors.toSet());
        Map<Long, WorkSalarySettlement> stMap = settlementMapper.selectBatchIds(settlementIds).stream()
                .collect(Collectors.toMap(WorkSalarySettlement::getId, s -> s));
        Set<Long> empIds = stMap.values().stream().map(WorkSalarySettlement::getEmploymentId).collect(Collectors.toSet());
        Map<Long, Employment> empMap = empIds.isEmpty() ? Map.of()
                : employmentMapper.selectBatchIds(empIds).stream()
                        .collect(Collectors.toMap(Employment::getId, e -> e));
        Set<Long> jobIds = empMap.values().stream().map(Employment::getJobId).collect(Collectors.toSet());
        Map<Long, JobPosition> jobMap = jobIds.isEmpty() ? Map.of()
                : jobPositionMapper.selectBatchIds(jobIds).stream()
                        .collect(Collectors.toMap(JobPosition::getId, j -> j));
        Set<Long> studentIds = appeals.stream().map(WorkSalaryAppeal::getStudentId).collect(Collectors.toSet());
        Map<Long, String> studentNames = studentIds.isEmpty() ? Map.of()
                : studentProfileMapper.selectBatchIds(studentIds).stream()
                        .collect(Collectors.toMap(StudentProfile::getId, StudentProfile::getName, (a, b) -> a));
        return appeals.stream().map(a -> {
            SalaryAppealVO vo = new SalaryAppealVO();
            vo.setId(a.getId());
            vo.setSettlementId(a.getSettlementId());
            vo.setStudentId(a.getStudentId());
            vo.setStudentName(studentNames.get(a.getStudentId()));
            vo.setAppealType(a.getAppealType());
            vo.setReason(a.getReason());
            vo.setStatus(a.getStatus());
            vo.setAdminRemark(a.getAdminRemark());
            vo.setCreateTime(a.getCreateTime());
            WorkSalarySettlement st = stMap.get(a.getSettlementId());
            if (st != null) {
                Employment emp = empMap.get(st.getEmploymentId());
                if (emp != null) {
                    JobPosition job = jobMap.get(emp.getJobId());
                    if (job != null) {
                        vo.setJobName(job.getJobName());
                    }
                }
            }
            return vo;
        }).toList();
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