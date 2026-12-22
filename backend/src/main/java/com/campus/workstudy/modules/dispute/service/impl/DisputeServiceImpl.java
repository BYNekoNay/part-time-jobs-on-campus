package com.campus.workstudy.modules.dispute.service.impl;

import com.campus.workstudy.common.util.PageUtil;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.workstudy.common.exception.BizException;
import com.campus.workstudy.common.result.ResultCode;
import com.campus.workstudy.modules.application.entity.Employment;
import com.campus.workstudy.modules.application.mapper.EmploymentMapper;
import com.campus.workstudy.modules.application.service.DepositService;
import com.campus.workstudy.modules.auth.entity.EmployerProfile;
import com.campus.workstudy.modules.auth.entity.StudentProfile;
import com.campus.workstudy.modules.auth.mapper.EmployerProfileMapper;
import com.campus.workstudy.modules.auth.mapper.StudentProfileMapper;
import com.campus.workstudy.modules.dispute.dto.DisputeAcceptRequest;
import com.campus.workstudy.modules.dispute.dto.DisputeCreateRequest;
import com.campus.workstudy.modules.dispute.dto.DisputeResolveRequest;
import com.campus.workstudy.modules.dispute.dto.DisputeStatementRequest;
import com.campus.workstudy.modules.dispute.entity.WorkDispute;
import com.campus.workstudy.modules.dispute.mapper.WorkDisputeMapper;
import com.campus.workstudy.modules.dispute.service.DisputeService;
import com.campus.workstudy.modules.dispute.vo.DisputeVO;
import com.campus.workstudy.modules.job.entity.JobPosition;
import com.campus.workstudy.modules.job.mapper.JobPositionMapper;
import com.campus.workstudy.modules.notice.service.MessageService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class DisputeServiceImpl implements DisputeService {

    private static final String ROLE_STUDENT = "STUDENT";
    private static final String ROLE_EMPLOYER = "EMPLOYER";
    private static final Set<String> DISPUTE_TYPES = Set.of(
            "WAGE_ARREARS", "JOB_MISMATCH", "WORK_TIME_ABNORMAL", "MALICIOUS_EVAL", "OTHER");

    private final WorkDisputeMapper disputeMapper;
    private final EmploymentMapper employmentMapper;
    private final JobPositionMapper jobPositionMapper;
    private final StudentProfileMapper studentProfileMapper;
    private final EmployerProfileMapper employerProfileMapper;
    private final DepositService depositService;
    private final MessageService messageService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(Long userId, DisputeCreateRequest request) {
        Long studentId = tryResolveStudent(userId);
        Long employerId = tryResolveEmployer(userId);
        String initiatorType;
        Long initiatorId;
        if (studentId != null) {
            initiatorType = ROLE_STUDENT;
            initiatorId = studentId;
        } else if (employerId != null) {
            initiatorType = ROLE_EMPLOYER;
            initiatorId = employerId;
        } else {
            throw new BizException(ResultCode.FORBIDDEN, "无权限发起纠纷", 403);
        }

        if (request.getEmploymentId() == null) {
            throw new BizException(ResultCode.BAD_REQUEST, "纠纷必须关联雇佣记录");
        }
        if (!StringUtils.hasText(request.getDisputeType()) || !DISPUTE_TYPES.contains(request.getDisputeType())) {
            throw new BizException(ResultCode.BAD_REQUEST, "不支持的纠纷类型: " + request.getDisputeType());
        }
        if (request.getEmploymentId() != null) {
            Employment employment = employmentMapper.selectById(request.getEmploymentId());
            if (employment == null) {
                throw new BizException(ResultCode.NOT_FOUND, "雇佣记录不存在");
            }
            boolean belongs = ROLE_STUDENT.equals(initiatorType)
                    ? employment.getStudentId().equals(initiatorId)
                    : employment.getEmployerId().equals(initiatorId);
            if (!belongs) {
                throw new BizException(ResultCode.FORBIDDEN, "只能发起与自身相关的纠纷", 403);
            }
        }

        Long dup = disputeMapper.selectCount(Wrappers.<WorkDispute>lambdaQuery()
                .eq(WorkDispute::getEmploymentId, request.getEmploymentId())
                .eq(WorkDispute::getInitiatorType, initiatorType)
                .eq(WorkDispute::getInitiatorId, initiatorId)
                .in(WorkDispute::getStatus, "PENDING", "PROCESSING"));
        if (dup != null && dup > 0) {
            throw new BizException(ResultCode.DATA_CONFLICT, "该雇佣已有你在处理中的纠纷，请勿重复发起");
        }
        WorkDispute dispute = new WorkDispute();
        dispute.setEmploymentId(request.getEmploymentId());
        dispute.setInitiatorType(initiatorType);
        dispute.setInitiatorId(initiatorId);
        dispute.setDisputeType(request.getDisputeType());
        dispute.setDescription(request.getDescription());
        dispute.setMaterialIds(request.getMaterialIds());
        dispute.setStatus("PENDING");
        dispute.setDepositFrozen(false);
        disputeMapper.insert(dispute);
        // 通知对方（被发起方）
        Employment emp = employmentMapper.selectById(request.getEmploymentId());
        if (emp != null) {
            if (ROLE_STUDENT.equals(initiatorType)) {
                messageService.notifyEmployer(emp.getEmployerId(), "DISPUTE", "收到新纠纷",
                        "学生对你单位的雇佣发起了纠纷：" + request.getDescription(), dispute.getId());
            } else {
                messageService.notifyStudent(emp.getStudentId(), "DISPUTE", "收到新纠纷",
                        "单位对你发起了纠纷：" + request.getDescription(), dispute.getId());
            }
        }
        return dispute.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void submitStatement(Long userId, Long disputeId, DisputeStatementRequest request) {
        WorkDispute dispute = requireDispute(disputeId);
        if (!"PROCESSING".equals(dispute.getStatus()) && !"PENDING".equals(dispute.getStatus())) {
            throw new BizException(ResultCode.ILLEGAL_STATE, "纠纷已结案，无法再提交说明");
        }
        Employment emp = dispute.getEmploymentId() != null ? employmentMapper.selectById(dispute.getEmploymentId()) : null;
        if (emp == null) {
            throw new BizException(ResultCode.BAD_REQUEST, "纠纷未关联雇佣，无法确定对方");
        }
        boolean isCounterpart = ROLE_STUDENT.equals(dispute.getInitiatorType())
                ? (tryResolveEmployer(userId) != null && tryResolveEmployer(userId).equals(emp.getEmployerId()))
                : (tryResolveStudent(userId) != null && tryResolveStudent(userId).equals(emp.getStudentId()));
        if (!isCounterpart) {
            throw new BizException(ResultCode.FORBIDDEN, "仅纠纷对方可提交说明", 403);
        }
        if (StringUtils.hasText(dispute.getPartyStatement())) {
            throw new BizException(ResultCode.DATA_CONFLICT, "对方说明已提交");
        }
        WorkDispute update = new WorkDispute();
        update.setId(dispute.getId());
        update.setPartyStatement(request.getPartyStatement());
        disputeMapper.updateById(update);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void accept(Long userId, Long disputeId, DisputeAcceptRequest request) {
        WorkDispute dispute = requireDispute(disputeId);
        if (!"PENDING".equals(dispute.getStatus())) {
            throw new BizException(ResultCode.ILLEGAL_STATE, "仅待受理纠纷可受理");
        }
        boolean freeze = Boolean.TRUE.equals(request.getFreezeDeposit());
        BigDecimal freezeAmount = BigDecimal.ZERO;
        if (freeze) {
            if (request.getFreezeAmount() == null || request.getFreezeAmount().signum() <= 0) {
                throw new BizException(ResultCode.BAD_REQUEST, "冻结保证金时必须填写大于 0 的冻结金额");
            }
            freezeAmount = request.getFreezeAmount();
        }
        // 条件更新，防止重复受理
        int rows = disputeMapper.update(null, new LambdaUpdateWrapper<WorkDispute>()
                .eq(WorkDispute::getId, dispute.getId())
                .eq(WorkDispute::getStatus, "PENDING")
                .set(WorkDispute::getStatus, "PROCESSING")
                .set(WorkDispute::getDepositFrozen, freeze)
                .set(WorkDispute::getFrozenAmount, freezeAmount));
        if (rows == 0) {
            throw new BizException(ResultCode.ILLEGAL_STATE, "纠纷状态已变化，请刷新后重试");
        }
        if (freeze) {
            freezeDeposit(dispute, freezeAmount);
        }
        notifyParties(dispute, "纠纷已受理", "你发起的纠纷已被受理，正在处理中。");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void resolve(Long userId, Long disputeId, DisputeResolveRequest request) {
        WorkDispute dispute = requireDispute(disputeId);
        if (!"PROCESSING".equals(dispute.getStatus())) {
            throw new BizException(ResultCode.ILLEGAL_STATE, "仅处理中的纠纷可调解结案");
        }
        if (!"DEDUCT".equals(request.getResolution()) && !"UNFREEZE".equals(request.getResolution())
                && !"REFUND".equals(request.getResolution()) && !"NORMAL".equals(request.getResolution())) {
            throw new BizException(ResultCode.BAD_REQUEST, "不支持的纠纷处理结论: " + request.getResolution());
        }
        if ("DEDUCT".equals(request.getResolution())) {
            if (!Boolean.TRUE.equals(dispute.getDepositFrozen())
                    || dispute.getFrozenAmount() == null || dispute.getFrozenAmount().signum() <= 0) {
                throw new BizException(ResultCode.BAD_REQUEST, "该纠纷未冻结保证金，无法选择扣款结论，请先受理并冻结保证金");
            }
            BigDecimal deductCheck = request.getDeductAmount() != null ? request.getDeductAmount() : request.getRefundAmount();
            if (deductCheck == null || deductCheck.signum() <= 0) {
                throw new BizException(ResultCode.BAD_REQUEST, "扣款结论必须填写大于 0 的扣款金额");
            }
            if (deductCheck.compareTo(dispute.getFrozenAmount()) > 0) {
                throw new BizException(ResultCode.BAD_REQUEST, "扣款金额不能超过冻结金额 " + dispute.getFrozenAmount());
            }
        }
        int rows = disputeMapper.update(null, new LambdaUpdateWrapper<WorkDispute>()
                .eq(WorkDispute::getId, dispute.getId())
                .eq(WorkDispute::getStatus, "PROCESSING")
                .set(WorkDispute::getStatus, "RESOLVED")
                .set(WorkDispute::getMediationRecord, request.getMediationRecord())
                .set(WorkDispute::getResolution, request.getResolution())
                .set(WorkDispute::getCertId, request.getCertId()));
        if (rows == 0) {
            throw new BizException(ResultCode.ILLEGAL_STATE, "纠纷状态已变化，请刷新后重试");
        }

        // 保证金处理：冻结中按结论扣款/解冻，解冻金额 = 冻结金额 - 扣款金额
        if (Boolean.TRUE.equals(dispute.getDepositFrozen())) {
            Long employerId = employerOf(dispute);
            BigDecimal frozenAmount = dispute.getFrozenAmount() == null ? BigDecimal.ZERO : dispute.getFrozenAmount();
            if (employerId != null && frozenAmount.signum() > 0) {
                if ("REFUND".equals(request.getResolution())) {
                    // 退还结论：生成 REFUNDED 流水，将冻结金额退回到可用余额
                    depositService.adjust(userId, employerId, "REFUNDED", frozenAmount,
                            "DISPUTE_" + dispute.getId() + "_REFUND", "纠纷结案退还保证金");
                } else {
                    BigDecimal deduct = BigDecimal.ZERO;
                    if ("DEDUCT".equals(request.getResolution())) {
                        deduct = request.getDeductAmount() != null ? request.getDeductAmount() : request.getRefundAmount();
                        if (deduct == null || deduct.signum() <= 0) {
                            throw new BizException(ResultCode.BAD_REQUEST, "扣款结论必须填写大于 0 的扣款金额");
                        }
                        if (deduct.compareTo(frozenAmount) > 0) {
                            throw new BizException(ResultCode.BAD_REQUEST, "扣款金额不能超过冻结金额 " + frozenAmount);
                        }
                        depositService.adjust(userId, employerId, "DEDUCTED", deduct,
                                "DISPUTE_" + dispute.getId() + "_DEDUCT", "纠纷扣款");
                    }
                    BigDecimal release = frozenAmount.subtract(deduct);
                    if (release.signum() > 0) {
                        depositService.adjust(userId, employerId, "UNFROZEN", release,
                                "DISPUTE_" + dispute.getId() + "_RELEASE", "纠纷结案解冻");
                    }
                }
            }
        }
        notifyParties(dispute, "纠纷已解决",
                "纠纷已处理完毕（" + request.getResolution() + "），请查看调解记录。");
    }

    @Override
    public Page<DisputeVO> page(Long userId, String userType, String status, Long page, Long size) {
        var wrapper = Wrappers.<WorkDispute>lambdaQuery();
        if (ROLE_STUDENT.equals(userType) || ROLE_EMPLOYER.equals(userType)) {
            // 学生/单位可见其发起的纠纷，以及与其参与雇佣相关的纠纷
            List<Long> ownEmps = employmentIdsByIdentity(userId, userType);
            List<Long> visibleEmpIds = (ownEmps == null || ownEmps.isEmpty()) ? List.of(-1L) : ownEmps;
            Long selfId = resolveSelfId(userId, userType);
            wrapper.and(w -> w.and(own -> own.eq(WorkDispute::getInitiatorType, userType)
                            .eq(WorkDispute::getInitiatorId, selfId))
                    .or(empIds -> empIds.in(WorkDispute::getEmploymentId, visibleEmpIds)));
        }
        wrapper.eq(StringUtils.hasText(status), WorkDispute::getStatus, status)
                .orderByDesc(WorkDispute::getId);
        Page<WorkDispute> paged = disputeMapper.selectPage(PageUtil.of(page, size), wrapper);
        Page<DisputeVO> voPage = new Page<>(paged.getCurrent(), paged.getSize(), paged.getTotal());
        voPage.setRecords(toVOList(paged.getRecords()));
        return voPage;
    }

    // ============ 内部方法 ============

    private WorkDispute requireDispute(Long id) {
        WorkDispute dispute = disputeMapper.selectById(id);
        if (dispute == null) {
            throw new BizException(ResultCode.NOT_FOUND, "纠纷不存在");
        }
        return dispute;
    }

    private Long initiatorIdOfUser(Long userId) {
        Long s = tryResolveStudent(userId);
        return s != null ? s : tryResolveEmployer(userId);
    }

    private Long resolveCounterpartId(WorkDispute dispute) {
        Employment emp = dispute.getEmploymentId() != null ? employmentMapper.selectById(dispute.getEmploymentId()) : null;
        if (emp == null) {
            throw new BizException(ResultCode.BAD_REQUEST, "纠纷未关联雇佣，无法确定对方");
        }
        if (ROLE_STUDENT.equals(dispute.getInitiatorType())) {
            return emp.getEmployerId();
        }
        return emp.getStudentId();
    }

    private Long employerOf(WorkDispute dispute) {
        Employment emp = dispute.getEmploymentId() != null ? employmentMapper.selectById(dispute.getEmploymentId()) : null;
        return emp == null ? null : emp.getEmployerId();
    }

    private Long employmentOfStudent(Long studentId) {
        Employment emp = employmentMapper.selectOne(Wrappers.<Employment>lambdaQuery()
                .eq(Employment::getStudentId, studentId).last("LIMIT 1"));
        return emp == null ? null : emp.getId();
    }

    private Long employmentOfEmployer(Long employerId) {
        Employment emp = employmentMapper.selectOne(Wrappers.<Employment>lambdaQuery()
                .eq(Employment::getEmployerId, employerId).last("LIMIT 1"));
        return emp == null ? null : emp.getId();
    }

    private Long resolveSelfId(Long userId, String userType) {
        return ROLE_STUDENT.equals(userType) ? tryResolveStudent(userId) : tryResolveEmployer(userId);
    }

    private List<Long> employmentIdsByIdentity(Long userId, String userType) {
        if (ROLE_STUDENT.equals(userType)) {
            return employmentMapper.selectList(Wrappers.<Employment>lambdaQuery()
                            .eq(Employment::getStudentId, resolveSelfId(userId, userType)))
                    .stream().map(Employment::getId).collect(Collectors.toList());
        }
        return employmentMapper.selectList(Wrappers.<Employment>lambdaQuery()
                        .eq(Employment::getEmployerId, resolveSelfId(userId, userType)))
                .stream().map(Employment::getId).collect(Collectors.toList());
    }

    private void notifyParties(WorkDispute dispute, String title, String content) {
        Long initiator = dispute.getInitiatorId();
        if (ROLE_STUDENT.equals(dispute.getInitiatorType())) {
            messageService.notifyStudent(initiator, "DISPUTE", title, content, dispute.getId());
            if (dispute.getEmploymentId() != null) {
                messageService.notifyEmployer(resolveCounterpartId(dispute), "DISPUTE", title, content, dispute.getId());
            }
        } else {
            messageService.notifyEmployer(initiator, "DISPUTE", title, content, dispute.getId());
            if (dispute.getEmploymentId() != null) {
                messageService.notifyStudent(resolveCounterpartId(dispute), "DISPUTE", title, content, dispute.getId());
            }
        }
    }

    private void freezeDeposit(WorkDispute dispute, BigDecimal amount) {
        Long employerId = employerOf(dispute);
        if (employerId == null) {
            throw new BizException(ResultCode.BAD_REQUEST, "纠纷未关联雇佣，无法冻结保证金");
        }
        depositService.adjust(dispute.getCreateBy(), employerId, "FROZEN",
                amount, "DISPUTE_" + dispute.getId() + "_FREEZE", "纠纷受理冻结保证金");
    }

    private List<DisputeVO> toVOList(List<WorkDispute> disputes) {
        if (disputes.isEmpty()) {
            return List.of();
        }
        Set<Long> empIds = disputes.stream().map(WorkDispute::getEmploymentId)
                .filter(java.util.Objects::nonNull).collect(Collectors.toSet());
        Map<Long, Employment> empMap = empIds.isEmpty() ? Map.of() : employmentMapper.selectBatchIds(empIds).stream()
                .collect(Collectors.toMap(Employment::getId, e -> e));
        Set<Long> jobIds = empMap.values().stream().map(Employment::getJobId).collect(Collectors.toSet());
        Map<Long, JobPosition> jobMap = jobIds.isEmpty() ? Map.of() : jobPositionMapper.selectBatchIds(jobIds).stream()
                .collect(Collectors.toMap(JobPosition::getId, j -> j));
        Set<Long> studentIds = empMap.values().stream().map(Employment::getStudentId).collect(Collectors.toSet());
        Set<Long> employerIds = empMap.values().stream().map(Employment::getEmployerId).collect(Collectors.toSet());
        Map<Long, String> studentNames = studentIds.isEmpty() ? Map.of() : studentProfileMapper.selectBatchIds(studentIds).stream()
                .collect(Collectors.toMap(StudentProfile::getId, StudentProfile::getName, (a, b) -> a));
        Map<Long, String> employerNames = employerIds.isEmpty() ? Map.of() : employerProfileMapper.selectBatchIds(employerIds).stream()
                .collect(Collectors.toMap(EmployerProfile::getId, EmployerProfile::getUnitName, (a, b) -> a));
        return disputes.stream().map(d -> {
            DisputeVO vo = new DisputeVO();
            vo.setId(d.getId());
            vo.setEmploymentId(d.getEmploymentId());
            vo.setInitiatorType(d.getInitiatorType());
            vo.setInitiatorId(d.getInitiatorId());
            vo.setDisputeType(d.getDisputeType());
            vo.setDescription(d.getDescription());
            vo.setMaterialIds(d.getMaterialIds());
            vo.setStatus(d.getStatus());
            vo.setPartyStatement(d.getPartyStatement());
            vo.setMediationRecord(d.getMediationRecord());
            vo.setCertId(d.getCertId());
            vo.setDepositFrozen(d.getDepositFrozen());
            vo.setResolution(d.getResolution());
            vo.setCreateTime(d.getCreateTime());
            Employment emp = d.getEmploymentId() != null ? empMap.get(d.getEmploymentId()) : null;
            if (emp != null) {
                JobPosition job = jobMap.get(emp.getJobId());
                vo.setJobName(job != null ? job.getJobName() : null);
                if (ROLE_STUDENT.equals(d.getInitiatorType())) {
                    vo.setInitiatorName(studentNames.get(d.getInitiatorId()));
                    vo.setCounterpartName(employerNames.get(emp.getEmployerId()));
                } else {
                    vo.setInitiatorName(employerNames.get(d.getInitiatorId()));
                    vo.setCounterpartName(studentNames.get(emp.getStudentId()));
                }
            }
            return vo;
        }).toList();
    }

    private Long tryResolveStudent(Long userId) {
        StudentProfile p = studentProfileMapper.selectOne(
                Wrappers.<StudentProfile>lambdaQuery().eq(StudentProfile::getUserId, userId).last("LIMIT 1"));
        return p == null ? null : p.getId();
    }

    private Long tryResolveEmployer(Long userId) {
        EmployerProfile p = employerProfileMapper.selectOne(
                Wrappers.<EmployerProfile>lambdaQuery().eq(EmployerProfile::getUserId, userId).last("LIMIT 1"));
        return p == null ? null : p.getId();
    }
}