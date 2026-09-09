package com.campus.workstudy.modules.dispute.service.impl;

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
        return dispute.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void submitStatement(Long userId, Long disputeId, DisputeStatementRequest request) {
        WorkDispute dispute = requireDispute(disputeId);
        Long counterId = resolveCounterpartId(dispute);
        if (!counterId.equals(initiatorIdOfUser(userId))) {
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
        WorkDispute update = new WorkDispute();
        update.setId(dispute.getId());
        update.setStatus("PROCESSING");
        if (Boolean.TRUE.equals(request.getFreezeDeposit())) {
            update.setDepositFrozen(true);
            freezeDeposit(dispute, true);
        } else {
            update.setDepositFrozen(false);
        }
        disputeMapper.updateById(update);
        notifyParties(dispute, "纠纷已受理", "你发起的纠纷已被受理，正在处理中。");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void resolve(Long userId, Long disputeId, DisputeResolveRequest request) {
        WorkDispute dispute = requireDispute(disputeId);
        if (!"PROCESSING".equals(dispute.getStatus()) && !"PENDING".equals(dispute.getStatus())) {
            throw new BizException(ResultCode.ILLEGAL_STATE, "非待处理纠纷不可调解完成");
        }
        WorkDispute update = new WorkDispute();
        update.setId(dispute.getId());
        update.setStatus("RESOLVED");
        update.setMediationRecord(request.getMediationRecord());
        update.setResolution(request.getResolution());
        update.setCertId(request.getCertId());
        disputeMapper.updateById(update);

        // 保证金处理：冻结中按结论解冻或扣款
        if (Boolean.TRUE.equals(dispute.getDepositFrozen())) {
            if ("DEDUCT".equals(request.getResolution())) {
                if (request.getRefundAmount() != null && request.getRefundAmount().signum() > 0) {
                    depositService.adjust(userId, employerOf(dispute), "DEDUCT",
                            request.getRefundAmount().negate(), "DISPUTE_" + dispute.getId(), "纠纷扣款");
                }
            } else {
                depositService.adjust(userId, employerOf(dispute), "UNFROZEN",
                        BigDecimal.ZERO, "DISPUTE_" + dispute.getId(), "纠纷解决解冻");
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
            Long selfId = resolveSelfId(userId, userType);
            wrapper.and(w -> w.eq(WorkDispute::getInitiatorId, selfId)
                    .or(empIds -> empIds.in(WorkDispute::getEmploymentId, ownEmps)));
        }
        wrapper.eq(StringUtils.hasText(status), WorkDispute::getStatus, status)
                .orderByDesc(WorkDispute::getId);
        Page<WorkDispute> paged = disputeMapper.selectPage(new Page<>(page, size), wrapper);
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

    private void freezeDeposit(WorkDispute dispute, boolean freeze) {
        Long employerId = employerOf(dispute);
        if (employerId == null) {
            return;
        }
        if (freeze) {
            depositService.adjust(dispute.getCreateBy(), employerId, "FROZEN",
                    BigDecimal.ZERO, "DISPUTE_" + dispute.getId(), "纠纷受理冻结保证金");
        }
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