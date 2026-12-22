package com.campus.workstudy.modules.salary.service.impl;

import com.campus.workstudy.common.util.PageUtil;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.workstudy.common.exception.BizException;
import com.campus.workstudy.common.result.ResultCode;
import com.campus.workstudy.modules.application.entity.Employment;
import com.campus.workstudy.modules.application.mapper.EmploymentMapper;
import com.campus.workstudy.modules.attendance.entity.WorkWorkhour;
import com.campus.workstudy.modules.attendance.mapper.WorkWorkhourMapper;
import com.campus.workstudy.modules.auth.entity.EmployerProfile;
import com.campus.workstudy.modules.auth.entity.User;
import com.campus.workstudy.modules.auth.mapper.UserMapper;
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

    private static final String STATUS_SUBMIT = "PENDING_SUBMIT";
    private static final String STATUS_ADMIN_REVIEW = "PENDING_ADMIN_REVIEW";
    private static final String STATUS_APPROVED = "APPROVED";
    private static final String STATUS_PAID = "PAID";
    private static final String STATUS_DISPUTING = "DISPUTING";

    private static final String CONFIRM_UNCONFIRMED = "UNCONFIRMED";
    private static final String CONFIRM_CONFIRMED = "CONFIRMED";

    private static final String APPEAL_PENDING = "PENDING_REVIEW";
    private static final String SETTLE_PER_SHIFT = "PER_SHIFT";
    private static final String PERIOD_DAY = "DAY";

    private final WorkSalarySettlementMapper settlementMapper;
    private final WorkSalaryAppealMapper appealMapper;
    private final WorkWorkhourMapper workhourMapper;
    private final EmploymentMapper employmentMapper;
    private final JobPositionMapper jobPositionMapper;
    private final StudentProfileMapper studentProfileMapper;
    private final EmployerProfileMapper employerProfileMapper;
    private final MessageService messageService;
    private final UserMapper userMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(Long userId, SalaryCreateRequest request) {
        if (request.getPeriodStart() == null || request.getPeriodEnd() == null
                || request.getPeriodEnd().isBefore(request.getPeriodStart())) {
            throw new BizException(ResultCode.BAD_REQUEST, "结算周期不合法");
        }
        // 拒绝未来周期：防止月中按整月结算后，剩余日期工时被重叠校验锁死无法结算
        if (request.getPeriodEnd().isAfter(LocalDate.now())) {
            throw new BizException(ResultCode.BAD_REQUEST, "结算周期不能包含未来日期，请选择截至今天的周期");
        }
        Long employerId = resolveEmployerId(userId);
        Employment employment = employmentMapper.selectById(request.getEmploymentId());
        if (employment == null || !employerId.equals(employment.getEmployerId())) {
            throw new BizException(ResultCode.NOT_FOUND, "雇佣记录不存在", 404);
        }

        // 周期重叠校验（区间相交），已存在的待提交结算单可直接覆盖修改
        List<WorkSalarySettlement> overlaps = settlementMapper.selectList(Wrappers.<WorkSalarySettlement>lambdaQuery()
                .eq(WorkSalarySettlement::getEmploymentId, request.getEmploymentId())
                .le(WorkSalarySettlement::getPeriodStart, request.getPeriodEnd())
                .ge(WorkSalarySettlement::getPeriodEnd, request.getPeriodStart()));
        WorkSalarySettlement editable = null;
        if (!overlaps.isEmpty()) {
            if (overlaps.size() == 1 && STATUS_SUBMIT.equals(overlaps.get(0).getStatus())) {
                editable = overlaps.get(0);
            } else {
                throw new BizException(ResultCode.DATA_CONFLICT, "结算周期与已有结算单重叠");
            }
        }

        BigDecimal deduction = request.getDeductionAmount() == null ? BigDecimal.ZERO
                : request.getDeductionAmount().setScale(2, RoundingMode.HALF_UP);
        if (deduction.signum() < 0) {
            throw new BizException(ResultCode.BAD_REQUEST, "扣除金额不能为负");
        }
        String deductionDetail = StringUtils.hasText(request.getDeductionDetail()) ? request.getDeductionDetail().trim() : "无";
        if (deduction.signum() > 0 && ("无".equals(deductionDetail) || "无扣除".equals(deductionDetail))) {
            throw new BizException(ResultCode.BAD_REQUEST, "存在扣除金额时必须填写扣除明细");
        }

        List<WorkWorkhour> confirmedRows = confirmedDayRows(request.getEmploymentId(),
                request.getPeriodStart(), request.getPeriodEnd(), editable == null ? null : editable.getId());
        if (confirmedRows.isEmpty()) {
            throw new BizException(ResultCode.BAD_REQUEST, "该周期没有已确认的日工时，无法生成结算单");
        }
        BigDecimal workHours = confirmedRows.stream().map(WorkWorkhour::getWorkHours)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        int shiftCount = (int) confirmedRows.stream()
                .filter(r -> r.getWorkHours() != null && r.getWorkHours().signum() > 0).count();
        if (workHours.signum() <= 0) {
            throw new BizException(ResultCode.BAD_REQUEST, "该周期已确认工时为 0，无法生成结算单");
        }

        JobPosition job = jobPositionMapper.selectById(employment.getJobId());
        boolean perShift = job != null && SETTLE_PER_SHIFT.equals(job.getSettlementType());
        BigDecimal unitPrice = employment.getSalaryStandard();
        BigDecimal gross = perShift
                ? unitPrice.multiply(BigDecimal.valueOf(shiftCount)).setScale(2, RoundingMode.HALF_UP)
                : workHours.multiply(unitPrice).setScale(2, RoundingMode.HALF_UP);
        if (deduction.compareTo(gross) > 0) {
            throw new BizException(ResultCode.BAD_REQUEST, "扣除金额不能超过应发工资");
        }
        BigDecimal paidBefore = editable == null || editable.getPaidAmount() == null
                ? BigDecimal.ZERO : editable.getPaidAmount();
        BigDecimal net = gross.subtract(deduction).setScale(2, RoundingMode.HALF_UP).subtract(paidBefore);
        if (net.signum() < 0) {
            throw new BizException(ResultCode.BAD_REQUEST,
                    "修正后应发 ¥" + gross.subtract(deduction) + " 低于已发放金额 ¥" + paidBefore + "，无法生成补发结算单");
        }

        WorkSalarySettlement st = editable == null ? new WorkSalarySettlement() : editable;
        st.setEmploymentId(employment.getId());
        st.setStudentId(employment.getStudentId());
        st.setEmployerId(employerId);
        st.setPeriodStart(request.getPeriodStart());
        st.setPeriodEnd(request.getPeriodEnd());
        st.setWorkHours(workHours);
        st.setShiftCount(shiftCount);
        st.setUnitPrice(unitPrice);
        st.setGrossAmount(gross);
        st.setDeductionAmount(deduction);
        st.setNetAmount(net);
        st.setDeductionDetail(deductionDetail);
        st.setStatus(STATUS_SUBMIT);
        st.setConfirmStatus(CONFIRM_UNCONFIRMED);
        st.setPaidAmount(paidBefore);
        if (editable == null) {
            settlementMapper.insert(st);
        } else {
            settlementMapper.updateById(st);
        }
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
        ensureNoDisputingWorkhours(st);
        transition(settlementId, STATUS_SUBMIT, STATUS_ADMIN_REVIEW, null);
        notifyAdmins("工资结算待审核", "单位提交了《" + jobNameOf(st) + "》的工资结算单（应发 ¥" + st.getGrossAmount()
                + "，实发 ¥" + st.getNetAmount() + "），请及时审核。", settlementId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void audit(Long userId, Long settlementId, SalaryAuditRequest request) {
        WorkSalarySettlement st = requireSettlement(settlementId);
        if (!STATUS_ADMIN_REVIEW.equals(st.getStatus())) {
            throw new BizException(ResultCode.ILLEGAL_STATE, "仅待管理员审核状态的结算单可审核");
        }
        if (Boolean.TRUE.equals(request.getApproved())) {
            ensureNoDisputingWorkhours(st);
        }
        String target = Boolean.TRUE.equals(request.getApproved()) ? STATUS_APPROVED : STATUS_SUBMIT;
        LambdaUpdateWrapper<WorkSalarySettlement> update = new LambdaUpdateWrapper<WorkSalarySettlement>()
                .eq(WorkSalarySettlement::getId, settlementId)
                .eq(WorkSalarySettlement::getStatus, STATUS_ADMIN_REVIEW)
                .set(WorkSalarySettlement::getStatus, target)
                .set(WorkSalarySettlement::getAuditTime, LocalDateTime.now());
        if (settlementMapper.update(null, update) == 0) {
            throw new BizException(ResultCode.ILLEGAL_STATE, "结算单状态已变化，请刷新后重试");
        }
        boolean approved = Boolean.TRUE.equals(request.getApproved());
        messageService.notifyEmployer(st.getEmployerId(), "SALARY", "工资审核结果",
                "《" + jobNameOf(st) + "》的工资结算单审核" + (approved ? "已通过，可发放工资。" : "被驳回，请修改后重新提交。")
                        + (StringUtils.hasText(request.getAdminRemark()) ? "（" + request.getAdminRemark() + "）" : ""),
                settlementId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void pay(Long userId, Long settlementId, SalaryPayRequest request) {
        WorkSalarySettlement st = requireSettlement(settlementId);
        if (!STATUS_APPROVED.equals(st.getStatus())) {
            throw new BizException(ResultCode.ILLEGAL_STATE, "仅已审核待发放的结算单可发放");
        }
        ensureNoDisputingWorkhours(st);
        LambdaUpdateWrapper<WorkSalarySettlement> update = new LambdaUpdateWrapper<WorkSalarySettlement>()
                .eq(WorkSalarySettlement::getId, settlementId)
                .eq(WorkSalarySettlement::getStatus, STATUS_APPROVED)
                .set(WorkSalarySettlement::getVoucherId, request.getVoucherId())
                .set(WorkSalarySettlement::getStatus, STATUS_PAID)
                .set(WorkSalarySettlement::getPayTime, LocalDateTime.now())
                .set(WorkSalarySettlement::getPaidAmount,
                        (st.getPaidAmount() == null ? BigDecimal.ZERO : st.getPaidAmount()).add(st.getNetAmount()));
        if (settlementMapper.update(null, update) == 0) {
            throw new BizException(ResultCode.ILLEGAL_STATE, "结算单状态已变化，请刷新后重试");
        }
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
        if (!STATUS_PAID.equals(st.getStatus())) {
            throw new BizException(ResultCode.ILLEGAL_STATE, "仅已发放的工资可确认收款");
        }
        if (CONFIRM_CONFIRMED.equals(st.getConfirmStatus())) {
            throw new BizException(ResultCode.DATA_CONFLICT, "已确认，无需重复操作");
        }
        int rows = settlementMapper.update(null, new LambdaUpdateWrapper<WorkSalarySettlement>()
                .eq(WorkSalarySettlement::getId, settlementId)
                .eq(WorkSalarySettlement::getStatus, STATUS_PAID)
                .eq(WorkSalarySettlement::getConfirmStatus, CONFIRM_UNCONFIRMED)
                .set(WorkSalarySettlement::getConfirmStatus, CONFIRM_CONFIRMED));
        if (rows == 0) {
            throw new BizException(ResultCode.DATA_CONFLICT, "已确认，无需重复操作");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long appeal(Long userId, Long settlementId, SalaryAppealRequest request) {
        Long studentId = resolveStudentId(userId);
        WorkSalarySettlement st = requireSettlement(settlementId);
        if (!studentId.equals(st.getStudentId())) {
            throw new BizException(ResultCode.FORBIDDEN, "无权申诉他人工资", 403);
        }
        Long appealCount = appealMapper.selectCount(Wrappers.<WorkSalaryAppeal>lambdaQuery()
                .eq(WorkSalaryAppeal::getSettlementId, settlementId));
        if (appealCount != null && appealCount > 0) {
            throw new BizException(ResultCode.DATA_CONFLICT, "同一结算单仅可申诉一次");
        }
        if (STATUS_DISPUTING.equals(st.getStatus())) {
            throw new BizException(ResultCode.DATA_CONFLICT, "该结算单已处于申诉中");
        }
        if (!STATUS_APPROVED.equals(st.getStatus()) && !STATUS_PAID.equals(st.getStatus())) {
            throw new BizException(ResultCode.ILLEGAL_STATE, "仅已审核或已发放的工资可申诉");
        }
        int rows = settlementMapper.update(null, new LambdaUpdateWrapper<WorkSalarySettlement>()
                .eq(WorkSalarySettlement::getId, settlementId)
                .in(WorkSalarySettlement::getStatus, STATUS_APPROVED, STATUS_PAID)
                .set(WorkSalarySettlement::getStatus, STATUS_DISPUTING));
        if (rows == 0) {
            throw new BizException(ResultCode.DATA_CONFLICT, "结算单状态已变化，请刷新后重试");
        }
        WorkSalaryAppeal appeal = new WorkSalaryAppeal();
        appeal.setSettlementId(settlementId);
        appeal.setStudentId(studentId);
        appeal.setAppealType(request.getAppealType());
        appeal.setReason(request.getReason());
        appeal.setStatus(APPEAL_PENDING);
        appeal.setPrevStatus(st.getStatus());
        appealMapper.insert(appeal);
        messageService.notifyAdmins("SALARY_APPEAL", "新的工资申诉待审核",
                "学生对工资结算单提出了申诉，请及时处理。", appeal.getId());
        return appeal.getId();
    }

    @Override
    public Page<SalarySettlementVO> page(Long userId, String userType, String status,
                                         LocalDate start, LocalDate end, Long page, Long size) {
        var wrapper = Wrappers.<WorkSalarySettlement>lambdaQuery();
        applyScope(wrapper, userId, userType);
        wrapper.le(end != null, WorkSalarySettlement::getPeriodStart, end)
                .ge(start != null, WorkSalarySettlement::getPeriodEnd, start)
                .eq(StringUtils.hasText(status), WorkSalarySettlement::getStatus, status)
                .orderByDesc(WorkSalarySettlement::getId);
        Page<WorkSalarySettlement> paged = settlementMapper.selectPage(PageUtil.of(page, size), wrapper);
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
            Long employerId = resolveEmployerId(userId);
            List<Long> settlementIds = settlementMapper.selectList(Wrappers.<WorkSalarySettlement>lambdaQuery()
                            .eq(WorkSalarySettlement::getEmployerId, employerId))
                    .stream().map(WorkSalarySettlement::getId).toList();
            if (settlementIds.isEmpty()) {
                wrapper.eq(WorkSalaryAppeal::getId, -1L);
            } else {
                wrapper.in(WorkSalaryAppeal::getSettlementId, settlementIds);
            }
        }
        wrapper.eq(StringUtils.hasText(status), WorkSalaryAppeal::getStatus, status)
                .orderByDesc(WorkSalaryAppeal::getId);
        Page<WorkSalaryAppeal> paged = appealMapper.selectPage(PageUtil.of(page, size), wrapper);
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
        boolean approved = Boolean.TRUE.equals(request.getApproved());
        int rows = appealMapper.update(null, new LambdaUpdateWrapper<WorkSalaryAppeal>()
                .eq(WorkSalaryAppeal::getId, appeal.getId())
                .eq(WorkSalaryAppeal::getStatus, APPEAL_PENDING)
                .set(WorkSalaryAppeal::getStatus, approved ? "APPROVED" : "REJECTED")
                .set(WorkSalaryAppeal::getAdminRemark, request.getAdminRemark()));
        if (rows == 0) {
            throw new BizException(ResultCode.ILLEGAL_STATE, "申诉已处理");
        }

        WorkSalarySettlement st = settlementMapper.selectById(appeal.getSettlementId());
        if (st == null) {
            return;
        }
        String jobName = jobNameOf(st);
        String prevStatus = appeal.getPrevStatus();
        if (approved) {
            // 申诉成立：回到待提交由单位修改重提；已发放单保留已发金额，重算时自动抵扣，避免全额重复发放
            settlementMapper.update(null, new LambdaUpdateWrapper<WorkSalarySettlement>()
                    .eq(WorkSalarySettlement::getId, st.getId())
                    .eq(WorkSalarySettlement::getStatus, STATUS_DISPUTING)
                    .set(WorkSalarySettlement::getStatus, STATUS_SUBMIT)
                    .set(WorkSalarySettlement::getConfirmStatus, CONFIRM_UNCONFIRMED)
                    .set(WorkSalarySettlement::getVoucherId, null)
                    .set(WorkSalarySettlement::getAuditTime, null));
            messageService.notifyStudent(st.getStudentId(), "SALARY", "工资申诉结果",
                    "《" + jobName + "》工资申诉已通过，单位将按修正后金额" +
                            (STATUS_PAID.equals(prevStatus) ? "补发差额。" : "重新结算。"), st.getId());
            messageService.notifyEmployer(st.getEmployerId(), "SALARY_APPEAL", "学生工资申诉已通过，请修改重提",
                    "《" + jobName + "》工资申诉已通过，结算单已返回待提交状态，请修改后重新送审。", st.getId());
        } else {
            // 申诉驳回：按申诉创建时记录的原状态恢复，不再用 confirmStatus 推断
            String restore = STATUS_APPROVED.equals(prevStatus) || STATUS_PAID.equals(prevStatus)
                    ? prevStatus : STATUS_PAID;
            settlementMapper.update(null, new LambdaUpdateWrapper<WorkSalarySettlement>()
                    .eq(WorkSalarySettlement::getId, st.getId())
                    .eq(WorkSalarySettlement::getStatus, STATUS_DISPUTING)
                    .set(WorkSalarySettlement::getStatus, restore));
            messageService.notifyStudent(st.getStudentId(), "SALARY", "工资申诉结果",
                    "《" + jobName + "》工资申诉已被驳回：" + (request.getAdminRemark() == null ? "无" : request.getAdminRemark()), st.getId());
            messageService.notifyEmployer(st.getEmployerId(), "SALARY_APPEAL", "学生工资申诉已驳回",
                    "《" + jobName + "》工资申诉已被驳回，结算单已恢复原状态。", st.getId());
        }
    }

    @Override
    public String exportCsv(Long userId, String userType, String status, LocalDate start, LocalDate end) {
        var wrapper = Wrappers.<WorkSalarySettlement>lambdaQuery();
        applyScope(wrapper, userId, userType);
        wrapper.le(end != null, WorkSalarySettlement::getPeriodStart, end)
                .ge(start != null, WorkSalarySettlement::getPeriodEnd, start)
                .eq(StringUtils.hasText(status), WorkSalarySettlement::getStatus, status)
                .orderByDesc(WorkSalarySettlement::getId);
        List<SalarySettlementVO> rows = toVOList(settlementMapper.selectList(wrapper));
        StringBuilder sb = new StringBuilder();
        // 列序保证"应发 − 扣除 = 实发"可复算；单位列供管理员跨单位对账；状态与列表页中文口径一致
        sb.append("结算单ID,单位,岗位,学生,周期开始,周期结束,工时,单价,应发金额,扣除金额,扣除说明,实发金额,已发金额,状态,发放时间\n");
        for (SalarySettlementVO r : rows) {
            sb.append(csv(r.getId())).append(',')
                    .append(csv(r.getUnitName())).append(',')
                    .append(csv(r.getJobName())).append(',')
                    .append(csv(r.getStudentName())).append(',')
                    .append(csv(r.getPeriodStart())).append(',')
                    .append(csv(r.getPeriodEnd())).append(',')
                    .append(csv(r.getWorkHours())).append(',')
                    .append(csv(r.getUnitPrice())).append(',')
                    .append(csv(r.getGrossAmount())).append(',')
                    .append(csv(r.getDeductionAmount() == null ? new BigDecimal("0.00") : r.getDeductionAmount())).append(',')
                    .append(csv(r.getDeductionDetail())).append(',')
                    .append(csv(r.getNetAmount())).append(',')
                    // 未发放单 paidAmount 为 null，按列表页口径输出 0.00
                    .append(csv(r.getPaidAmount() == null ? new BigDecimal("0.00") : r.getPaidAmount())).append(',')
                    .append(csv(statusLabel(r.getStatus()))).append(',')
                    .append(csv(r.getPayTime())).append('\n');
        }
        return sb.toString();
    }

    /** 导出状态中文映射，与前端工资状态字典一致 */
    private String statusLabel(String status) {
        if (status == null) {
            return "";
        }
        return switch (status) {
            case STATUS_SUBMIT -> "待提交";
            case STATUS_ADMIN_REVIEW -> "待管理员审核";
            case STATUS_APPROVED -> "已审核待发放";
            case STATUS_PAID -> "已发放";
            case STATUS_DISPUTING -> "申诉中";
            default -> status;
        };
    }

    private String csv(Object value) {
        if (value == null) {
            return "";
        }
        String s = String.valueOf(value);
        if (s.contains(",") || s.contains("\"") || s.contains("\n")) {
            return "\"" + s.replace("\"", "\"\"") + "\"";
        }
        return s;
    }

    // ===================== 内部方法 =====================

    private void transition(Long settlementId, String from, String to, LocalDateTime auditTime) {
        LambdaUpdateWrapper<WorkSalarySettlement> update = new LambdaUpdateWrapper<WorkSalarySettlement>()
                .eq(WorkSalarySettlement::getId, settlementId)
                .eq(WorkSalarySettlement::getStatus, from)
                .set(WorkSalarySettlement::getStatus, to);
        if (auditTime != null) {
            update.set(WorkSalarySettlement::getAuditTime, auditTime);
        }
        if (settlementMapper.update(null, update) == 0) {
            throw new BizException(ResultCode.ILLEGAL_STATE, "结算单状态已变化，请刷新后重试");
        }
    }

    /**
     * 仅统计 DAY 粒度的已确认工时，排除已被其他有效结算单覆盖的工时。
     */
    private List<WorkWorkhour> confirmedDayRows(Long employmentId, LocalDate start, LocalDate end, Long selfId) {
        List<WorkWorkhour> rows = workhourMapper.selectList(Wrappers.<WorkWorkhour>lambdaQuery()
                .eq(WorkWorkhour::getEmploymentId, employmentId)
                .eq(WorkWorkhour::getStatPeriod, PERIOD_DAY)
                .eq(WorkWorkhour::getConfirmStatus, "CONFIRMED")
                .ge(WorkWorkhour::getPeriodStart, start)
                .le(WorkWorkhour::getPeriodEnd, end));
        if (rows.isEmpty()) {
            return List.of();
        }
        List<WorkSalarySettlement> settled = settlementMapper.selectList(
                Wrappers.<WorkSalarySettlement>lambdaQuery()
                        .eq(WorkSalarySettlement::getEmploymentId, employmentId)
                        .ne(WorkSalarySettlement::getStatus, STATUS_SUBMIT)
                        .ne(selfId != null, WorkSalarySettlement::getId, selfId));
        return rows.stream()
                .filter(w -> settled.stream().noneMatch(s -> covered(w, s)))
                .toList();
    }

    private boolean covered(WorkWorkhour workhour, WorkSalarySettlement settlement) {
        return !workhour.getPeriodStart().isBefore(settlement.getPeriodStart())
                && !workhour.getPeriodEnd().isAfter(settlement.getPeriodEnd());
    }

    /** 提交/审核通过/发放前校验：结算周期内不得存在申诉中（DISPUTING）的日工时，防止按旧金额发放争议工时 */
    private void ensureNoDisputingWorkhours(WorkSalarySettlement st) {
        Long cnt = workhourMapper.selectCount(Wrappers.<WorkWorkhour>lambdaQuery()
                .eq(WorkWorkhour::getEmploymentId, st.getEmploymentId())
                .eq(WorkWorkhour::getStatPeriod, PERIOD_DAY)
                .ge(WorkWorkhour::getPeriodStart, st.getPeriodStart())
                .le(WorkWorkhour::getPeriodEnd, st.getPeriodEnd())
                .eq(WorkWorkhour::getConfirmStatus, "DISPUTING"));
        if (cnt != null && cnt > 0) {
            throw new BizException(ResultCode.ILLEGAL_STATE,
                    "结算周期内存在申诉中的工时，请先处理工时申诉并重新生成结算单后再操作");
        }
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
                    vo.setSettlementType(job.getSettlementType());
                }
            }
            vo.setPeriodStart(s.getPeriodStart());
            vo.setPeriodEnd(s.getPeriodEnd());
            vo.setWorkHours(s.getWorkHours());
            vo.setShiftCount(s.getShiftCount());
            vo.setUnitPrice(s.getUnitPrice());
            vo.setGrossAmount(s.getGrossAmount());
            vo.setDeductionAmount(s.getDeductionAmount());
            vo.setPaidAmount(s.getPaidAmount());
            vo.setNetAmount(s.getNetAmount());
            vo.setDeductionDetail(s.getDeductionDetail());
            vo.setStatus(s.getStatus());
            vo.setVoucherId(s.getVoucherId());
            vo.setConfirmStatus(s.getConfirmStatus());
            vo.setAuditTime(s.getAuditTime());
            vo.setPayTime(s.getPayTime());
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

    private void notifyAdmins(String title, String content, Long bizId) {
        if (userMapper == null) {
            return;
        }
        List<User> admins = userMapper.selectList(Wrappers.<User>lambdaQuery()
                .eq(User::getUserType, "ADMIN"));
        for (User admin : admins) {
            messageService.notify(admin.getId(), "SALARY", title, content, bizId);
        }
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
