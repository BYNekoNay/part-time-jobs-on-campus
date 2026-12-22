package com.campus.workstudy.modules.application.service.impl;

import com.campus.workstudy.common.util.PageUtil;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.workstudy.common.exception.BizException;
import com.campus.workstudy.common.result.ResultCode;
import com.campus.workstudy.modules.application.entity.Application;
import com.campus.workstudy.modules.application.entity.Employment;
import com.campus.workstudy.modules.application.mapper.ApplicationMapper;
import com.campus.workstudy.modules.application.mapper.EmploymentMapper;
import com.campus.workstudy.modules.application.mapper.WorkEmploymentExitMapper;
import com.campus.workstudy.modules.application.entity.WorkEmploymentExit;
import org.springframework.util.StringUtils;
import com.campus.workstudy.modules.application.service.EmploymentService;
import com.campus.workstudy.modules.application.vo.EmploymentVO;
import com.campus.workstudy.modules.auth.entity.EmployerProfile;
import com.campus.workstudy.modules.auth.entity.StudentProfile;
import com.campus.workstudy.modules.auth.mapper.EmployerProfileMapper;
import com.campus.workstudy.modules.auth.mapper.StudentProfileMapper;
import com.campus.workstudy.modules.job.entity.JobPosition;
import com.campus.workstudy.modules.job.mapper.JobPositionMapper;
import com.campus.workstudy.modules.notice.service.MessageService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class EmploymentServiceImpl implements EmploymentService {

    private static final String ROLE_EMPLOYER = "EMPLOYER";
    private static final String ROLE_STUDENT = "STUDENT";

    private static final String STATUS_ACTIVE = "ACTIVE";
    private static final String STATUS_EXIT_PENDING = "EXIT_PENDING";
    private static final String STATUS_EXITED = "EXITED";
    private static final String STATUS_COMPLETED = "COMPLETED";

    private final EmploymentMapper employmentMapper;
    private final ApplicationMapper applicationMapper;
    private final JobPositionMapper jobPositionMapper;
    private final StudentProfileMapper studentProfileMapper;
    private final EmployerProfileMapper employerProfileMapper;
    private final MessageService messageService;
    private final WorkEmploymentExitMapper exitMapper;

    @Override
    public Page<EmploymentVO> page(Long userId, String userType, String status, Long page, Long size) {
        var wrapper = Wrappers.<Employment>lambdaQuery();
        if (ROLE_STUDENT.equals(userType)) {
            wrapper.eq(Employment::getStudentId, resolveStudentId(userId));
        } else if (ROLE_EMPLOYER.equals(userType)) {
            wrapper.eq(Employment::getEmployerId, resolveEmployerId(userId));
        }
        wrapper.eq(StringUtils.hasText(status), Employment::getStatus, status)
                .orderByDesc(Employment::getId);
        Page<Employment> paged = employmentMapper.selectPage(PageUtil.of(page, size), wrapper);
        List<EmploymentVO> records = toVOList(paged.getRecords());
        Page<EmploymentVO> voPage = new Page<>(paged.getCurrent(), paged.getSize(), paged.getTotal());
        voPage.setRecords(records);
        return voPage;
    }

    @Override
    public EmploymentVO detail(Long userId, String userType, Long employmentId) {
        Employment employment = employmentMapper.selectById(employmentId);
        if (employment == null) {
            throw new BizException(ResultCode.NOT_FOUND, "雇佣记录不存在");
        }
        if (ROLE_STUDENT.equals(userType) && !employment.getStudentId().equals(resolveStudentId(userId))
                || ROLE_EMPLOYER.equals(userType) && !employment.getEmployerId().equals(resolveEmployerId(userId))) {
            throw new BizException(ResultCode.FORBIDDEN, "无权查看", 403);
        }
        return toVO(employment, jobMapOf(List.of(employment)), Map.of(), Map.of());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void requestExit(Long userId, Long employmentId, String reason) {
        Long studentId = resolveStudentId(userId);
        if (!StringUtils.hasText(reason)) {
            throw new BizException(ResultCode.BAD_REQUEST, "请填写退出原因");
        }
        Employment employment = requireOwned(employmentId);
        if (!employment.getStudentId().equals(studentId)) {
            throw new BizException(ResultCode.FORBIDDEN, "无权操作", 403);
        }
        int rows = employmentMapper.update(null, new LambdaUpdateWrapper<Employment>()
                .eq(Employment::getId, employmentId)
                .eq(Employment::getStatus, STATUS_ACTIVE)
                .set(Employment::getStatus, STATUS_EXIT_PENDING));
        if (rows == 0) {
            throw new BizException(ResultCode.ILLEGAL_STATE, "仅生效中的雇佣可申请退出");
        }
        WorkEmploymentExit exit = new WorkEmploymentExit();
        exit.setEmploymentId(employmentId);
        exit.setStudentId(studentId);
        exit.setReason(reason);
        exit.setStatus("PENDING_REVIEW");
        exit.setDeadline(LocalDateTime.now().plusDays(3));
        exitMapper.insert(exit);
        messageService.notifyEmployer(employment.getEmployerId(), "EMPLOYMENT",
                "学生申请退出雇佣", "有学生申请退出《" + jobNameOf(employment.getJobId()) + "》，请及时审批。", employmentId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void auditExit(Long userId, Long employmentId, boolean approved) {
        Long employerId = resolveEmployerId(userId);
        Employment employment = requireOwned(employmentId);
        if (!employment.getEmployerId().equals(employerId)) {
            throw new BizException(ResultCode.FORBIDDEN, "无权操作", 403);
        }
        LambdaUpdateWrapper<Employment> update = new LambdaUpdateWrapper<Employment>()
                .eq(Employment::getId, employmentId)
                .eq(Employment::getStatus, STATUS_EXIT_PENDING)
                .set(Employment::getStatus, approved ? STATUS_EXITED : STATUS_ACTIVE);
        if (approved) {
            update.set(Employment::getEndTime, LocalDateTime.now());
        }
        int rows = employmentMapper.update(null, update);
        if (rows == 0) {
            throw new BizException(ResultCode.ILLEGAL_STATE, "当前雇佣状态不允许审批退出");
        }
        if (approved) {
            releaseSlot(employment.getJobId());
            closeApplication(employment.getApplicationId());
        }
        exitMapper.update(null, new LambdaUpdateWrapper<WorkEmploymentExit>()
                .eq(WorkEmploymentExit::getEmploymentId, employmentId)
                .eq(WorkEmploymentExit::getStatus, "PENDING_REVIEW")
                .set(WorkEmploymentExit::getStatus, approved ? "APPROVED" : "REJECTED")
                .set(WorkEmploymentExit::getAuditBy, userId)
                .set(WorkEmploymentExit::getAuditTime, LocalDateTime.now()));
        messageService.notifyStudent(employment.getStudentId(), "EMPLOYMENT",
                approved ? "退出申请已通过" : "退出申请被拒绝",
                approved ? "你的退出申请已通过，雇佣关系已终止。" : "你的退出申请被拒绝，雇佣关系保持生效。", employmentId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void terminate(Long userId, Long employmentId) {
        Long employerId = resolveEmployerId(userId);
        Employment employment = requireOwned(employmentId);
        if (!employment.getEmployerId().equals(employerId)) {
            throw new BizException(ResultCode.FORBIDDEN, "无权操作", 403);
        }
        int rows = employmentMapper.update(null, new LambdaUpdateWrapper<Employment>()
                .eq(Employment::getId, employmentId)
                .in(Employment::getStatus, STATUS_ACTIVE, STATUS_EXIT_PENDING)
                .set(Employment::getStatus, STATUS_COMPLETED)
                .set(Employment::getEndTime, LocalDateTime.now()));
        if (rows == 0) {
            throw new BizException(ResultCode.ILLEGAL_STATE, "当前雇佣状态不允许结束");
        }
        releaseSlot(employment.getJobId());
        closeApplication(employment.getApplicationId());
        messageService.notifyStudent(employment.getStudentId(), "EMPLOYMENT",
                "雇佣已结束", "单位已结束《" + jobNameOf(employment.getJobId()) + "》的雇佣关系。", employmentId);
    }

    /** 雇佣退出/结束后同步关闭报名，使学生可重新报名同一岗位并通过 active_key 唯一约束 */
    private void closeApplication(Long applicationId) {
        if (applicationId == null) {
            return;
        }
        applicationMapper.update(null, new LambdaUpdateWrapper<Application>()
                .eq(Application::getId, applicationId)
                .in(Application::getStatus, STATUS_ACTIVE)
                .set(Application::getStatus, "CANCELLED"));
    }

    private void releaseSlot(Long jobId) {
        if (jobId == null) {
            return;
        }
        jobPositionMapper.update(null, Wrappers.<JobPosition>lambdaUpdate()
                .setSql("hired_count = hired_count - 1")
                .eq(JobPosition::getId, jobId)
                .apply("hired_count > 0"));
    }

    private Employment requireOwned(Long employmentId) {
        Employment employment = employmentMapper.selectById(employmentId);
        if (employment == null) {
            throw new BizException(ResultCode.NOT_FOUND, "雇佣记录不存在");
        }
        return employment;
    }

    private String jobNameOf(Long jobId) {
        JobPosition job = jobId == null ? null : jobPositionMapper.selectById(jobId);
        return job == null ? "岗位" : job.getJobName();
    }

    private List<EmploymentVO> toVOList(List<Employment> employments) {
        if (employments.isEmpty()) {
            return List.of();
        }
        Map<Long, JobPosition> jobMap = jobMapOf(employments);
        Set<Long> employerIds = employments.stream().map(Employment::getEmployerId).collect(Collectors.toSet());
        Set<Long> studentIds = employments.stream().map(Employment::getStudentId).collect(Collectors.toSet());
        Map<Long, String> unitNames = employerProfileMapper.selectBatchIds(employerIds).stream()
                .collect(Collectors.toMap(EmployerProfile::getId, EmployerProfile::getUnitName, (a, b) -> a));
        Map<Long, String> studentNames = studentProfileMapper.selectBatchIds(studentIds).stream()
                .collect(Collectors.toMap(StudentProfile::getId, StudentProfile::getName, (a, b) -> a));
        return employments.stream().map(e -> toVO(e, jobMap, unitNames, studentNames)).toList();
    }

    private Map<Long, JobPosition> jobMapOf(List<Employment> employments) {
        Set<Long> jobIds = employments.stream().map(Employment::getJobId).collect(Collectors.toSet());
        if (jobIds.isEmpty()) {
            return Map.of();
        }
        return jobPositionMapper.selectBatchIds(jobIds).stream()
                .collect(Collectors.toMap(JobPosition::getId, j -> j, (a, b) -> a));
    }

    private EmploymentVO toVO(Employment e, Map<Long, JobPosition> jobMap,
                              Map<Long, String> unitNames, Map<Long, String> studentNames) {
        EmploymentVO vo = new EmploymentVO();
        vo.setId(e.getId());
        vo.setApplicationId(e.getApplicationId());
        vo.setJobId(e.getJobId());
        vo.setStudentId(e.getStudentId());
        vo.setEmployerId(e.getEmployerId());
        vo.setSalaryStandard(e.getSalaryStandard());
        vo.setSettlementType(e.getSettlementType());
        vo.setStatus(e.getStatus());
        vo.setStartTime(e.getStartTime());
        vo.setEndTime(e.getEndTime());
        vo.setDepositStatus(e.getDepositStatus());
        vo.setCreateTime(e.getCreateTime());
        JobPosition job = jobMap.get(e.getJobId());
        if (job != null) {
            vo.setJobName(job.getJobName());
        }
        vo.setUnitName(unitNames.get(e.getEmployerId()));
        vo.setStudentName(studentNames.get(e.getStudentId()));
        return vo;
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