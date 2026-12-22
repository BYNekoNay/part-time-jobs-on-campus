package com.campus.workstudy.modules.application.service.impl;

import com.campus.workstudy.common.util.PageUtil;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.workstudy.common.exception.BizException;
import com.campus.workstudy.common.result.ResultCode;
import com.campus.workstudy.modules.application.dto.AppealAuditRequest;
import com.campus.workstudy.modules.application.dto.AppealCreateRequest;
import com.campus.workstudy.modules.application.dto.ApplicationBatchReviewRequest;
import com.campus.workstudy.modules.application.dto.ApplicationConfirmRequest;
import com.campus.workstudy.modules.application.dto.ApplicationCreateRequest;
import com.campus.workstudy.modules.application.dto.ApplicationReviewRequest;
import com.campus.workstudy.modules.application.entity.Application;
import com.campus.workstudy.modules.application.entity.ApplicationAppeal;
import com.campus.workstudy.modules.application.entity.Employment;
import com.campus.workstudy.modules.application.mapper.ApplicationAppealMapper;
import com.campus.workstudy.modules.application.mapper.ApplicationMapper;
import com.campus.workstudy.modules.application.mapper.EmploymentMapper;
import com.campus.workstudy.modules.application.service.ApplicationService;
import com.campus.workstudy.modules.application.vo.AppealVO;
import com.campus.workstudy.modules.application.vo.ApplicationVO;
import com.campus.workstudy.modules.auth.entity.EmployerProfile;
import com.campus.workstudy.modules.reputation.entity.WorkBlacklist;
import com.campus.workstudy.modules.reputation.mapper.WorkBlacklistMapper;
import com.campus.workstudy.modules.auth.entity.StudentProfile;
import com.campus.workstudy.modules.auth.mapper.EmployerProfileMapper;
import com.campus.workstudy.modules.auth.mapper.StudentProfileMapper;
import com.campus.workstudy.modules.job.entity.JobPosition;
import com.campus.workstudy.modules.job.mapper.JobPositionMapper;
import com.campus.workstudy.modules.notice.service.MessageService;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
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
public class ApplicationServiceImpl implements ApplicationService {

    private static final String ROLE_ADMIN = "ADMIN";
    private static final String ROLE_EMPLOYER = "EMPLOYER";
    private static final String ROLE_STUDENT = "STUDENT";
    private static final String STATUS_PUBLISHED = "PUBLISHED";
    private static final String STATUS_PENDING_REVIEW = "PENDING_REVIEW";
    private static final String STATUS_AWAIT_CONFIRM = "AWAIT_STUDENT_CONFIRM";
    private static final String STATUS_ACTIVE = "ACTIVE";
    private static final String STATUS_UNIT_REJECTED = "UNIT_REJECTED";
    private static final String STATUS_CANCELLED = "CANCELLED";
    private static final String STATUS_APPEALING = "APPEALING";
    private static final String APPEAL_OPEN = "PENDING_REVIEW";
    private static final int CONFIRM_TIMEOUT_HOURS = 24;
    private static final int APPEAL_VALID_DAYS = 7;

    private final ApplicationMapper applicationMapper;
    private final ApplicationAppealMapper appealMapper;
    private final EmploymentMapper employmentMapper;
    private final JobPositionMapper jobPositionMapper;
    private final StudentProfileMapper studentProfileMapper;
    private final EmployerProfileMapper employerProfileMapper;
    private final MessageService messageService;
    private final WorkBlacklistMapper blacklistMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(Long userId, ApplicationCreateRequest request) {
        Long studentId = resolveStudentId(userId);
        JobPosition job = jobPositionMapper.selectById(request.getJobId());
        if (job == null) {
            throw new BizException(ResultCode.NOT_FOUND, "岗位不存在");
        }
        if (!STATUS_PUBLISHED.equals(job.getStatus())) {
            throw new BizException(ResultCode.ILLEGAL_STATE, "岗位未在招聘中");
        }
        StudentProfile student = studentProfileMapper.selectById(studentId);
        if (student != null && student.getReputationScore() != null
                && student.getReputationScore().compareTo(new java.math.BigDecimal("60")) < 0) {
            throw new BizException(ResultCode.FORBIDDEN, "信誉分低于 60 分，暂限制报名", 403);
        }
        Long black = blacklistMapper.selectCount(Wrappers.<WorkBlacklist>lambdaQuery()
                .eq(WorkBlacklist::getTargetType, "STUDENT")
                .eq(WorkBlacklist::getTargetId, studentId)
                .eq(WorkBlacklist::getStatus, "ACTIVE")
                .and(w -> w.isNull(WorkBlacklist::getReleaseTime).or().gt(WorkBlacklist::getReleaseTime, java.time.LocalDateTime.now())));
        if (black != null && black > 0) {
            throw new BizException(ResultCode.FORBIDDEN, "账号已被列入黑名单，暂限制报名", 403);
        }
        if (job.getHiredCount() != null && job.getRecruitCount() != null
                && job.getHiredCount() >= job.getRecruitCount()) {
            throw new BizException(ResultCode.DATA_CONFLICT, "岗位名额已满");
        }
        Long activeCount = applicationMapper.selectCount(Wrappers.<Application>lambdaQuery()
                .eq(Application::getStudentId, studentId)
                .eq(Application::getJobId, request.getJobId())
                .in(Application::getStatus, List.of(
                        STATUS_PENDING_REVIEW, STATUS_AWAIT_CONFIRM, STATUS_ACTIVE, STATUS_APPEALING)));
        if (activeCount > 0) {
            throw new BizException(ResultCode.DATA_CONFLICT, "您已报名该岗位，请勿重复报名");
        }

        Application application = new Application();
        application.setJobId(request.getJobId());
        application.setStudentId(studentId);
        application.setResumeId(request.getResumeId());
        application.setApplyReason(request.getApplyReason());
        application.setPersonalStrengths(request.getPersonalStrengths());
        application.setFreeTime(request.getFreeTime());
        application.setStatus(STATUS_PENDING_REVIEW);
        applicationMapper.insert(application);
        messageService.notifyEmployer(job.getEmployerId(), "APPLICATION", "收到新的报名",
                "有学生报名了你的岗位《" + job.getJobName() + "》，请及时审核。", application.getId());
        return application.getId();
    }

    @Override
    public Page<ApplicationVO> page(Long userId, String userType, String status, Long jobId, Long page, Long size) {
        var wrapper = Wrappers.<Application>lambdaQuery();
        if (ROLE_STUDENT.equals(userType)) {
            wrapper.eq(Application::getStudentId, resolveStudentId(userId));
        } else if (ROLE_EMPLOYER.equals(userType)) {
            Long employerId = resolveEmployerId(userId);
            Set<Long> jobIds = jobIdsOfEmployer(employerId);
            if (jobIds.isEmpty()) {
                jobIds = Set.of(-1L);
            }
            wrapper.in(Application::getJobId, jobIds);
        }
        wrapper.eq(StringUtils.hasText(status), Application::getStatus, status)
                .eq(jobId != null, Application::getJobId, jobId)
                .orderByDesc(Application::getId);

        Page<Application> paged = applicationMapper.selectPage(PageUtil.of(page, size), wrapper);
        List<ApplicationVO> records = toVOList(paged.getRecords());
        Page<ApplicationVO> voPage = new Page<>(paged.getCurrent(), paged.getSize(), paged.getTotal());
        voPage.setRecords(records);
        return voPage;
    }

    @Override
    public ApplicationVO detail(Long userId, String userType, Long applicationId) {
        Application application = requireApplication(applicationId);
        checkViewPermission(userId, userType, application);
        return toVO(application);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancel(Long userId, Long applicationId) {
        Long studentId = resolveStudentId(userId);
        Application application = requireApplication(applicationId);
        if (!application.getStudentId().equals(studentId)) {
            throw new BizException(ResultCode.FORBIDDEN, "无权操作", 403);
        }
        if (!STATUS_PENDING_REVIEW.equals(application.getStatus())) {
            throw new BizException(ResultCode.ILLEGAL_STATE, "仅待审核报名可撤销");
        }
        int rows = applicationMapper.update(null, new LambdaUpdateWrapper<Application>()
                .eq(Application::getId, applicationId)
                .eq(Application::getStatus, STATUS_PENDING_REVIEW)
                .set(Application::getStatus, STATUS_CANCELLED));
        if (rows == 0) {
            throw new BizException(ResultCode.ILLEGAL_STATE, "报名状态已变化，请刷新后重试");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void review(Long userId, ApplicationReviewRequest request) {
        doReview(userId, request.getApplicationId(), request.getApproved(), request.getRejectReason());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int batchReview(Long userId, ApplicationBatchReviewRequest request) {
        if (request.getApplicationIds().size() > 100) {
            throw new BizException(ResultCode.BAD_REQUEST, "单次批量审核最多 100 条");
        }
        List<Long> ids = request.getApplicationIds().stream().distinct().toList();
        int count = 0;
        for (Long applicationId : ids) {
            doReview(userId, applicationId, request.getApproved(), request.getRejectReason());
            count++;
        }
        return count;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void confirm(Long userId, Long applicationId, ApplicationConfirmRequest request) {
        Long studentId = resolveStudentId(userId);
        Application application = requireApplication(applicationId);
        if (!application.getStudentId().equals(studentId)) {
            throw new BizException(ResultCode.FORBIDDEN, "无权操作", 403);
        }
        if (!STATUS_AWAIT_CONFIRM.equals(application.getStatus())) {
            throw new BizException(ResultCode.ILLEGAL_STATE, "当前状态无需确认录用");
        }
        JobPosition confirmJob = jobPositionMapper.selectById(application.getJobId());
        if (confirmJob == null || !STATUS_PUBLISHED.equals(confirmJob.getStatus())) {
            throw new BizException(ResultCode.ILLEGAL_STATE, "岗位已下架，无法确认录用");
        }
        if (application.getConfirmDeadline() != null && application.getConfirmDeadline().isBefore(LocalDateTime.now())) {
            expireOne(application);
            throw new BizException(ResultCode.ILLEGAL_STATE, "确认已超时，名额已释放");
        }
        boolean confirmed = Boolean.TRUE.equals(request.getConfirmed());
        // 条件更新抢占状态变更权，防止并发重复确认/重复释放名额
        int rows = applicationMapper.update(null, new LambdaUpdateWrapper<Application>()
                .eq(Application::getId, applicationId)
                .eq(Application::getStatus, STATUS_AWAIT_CONFIRM)
                .set(Application::getStatus, confirmed ? STATUS_ACTIVE : STATUS_CANCELLED)
                .set(Application::getConfirmTime, LocalDateTime.now()));
        if (rows == 0) {
            throw new BizException(ResultCode.ILLEGAL_STATE, "报名状态已变化，请刷新后重试");
        }
        JobPosition job = jobPositionMapper.selectById(application.getJobId());
        if (confirmed) {
            createEmployment(application);
            if (job != null) {
                messageService.notifyEmployer(job.getEmployerId(), "APPLICATION", "学生已确认录用",
                        "有学生已确认接受《" + job.getJobName() + "》的录用，雇佣关系已生效。", applicationId);
            }
        } else {
            releaseSlot(application.getJobId());
            if (job != null) {
                messageService.notifyEmployer(job.getEmployerId(), "APPLICATION", "学生拒绝录用",
                        "有学生拒绝了《" + job.getJobName() + "》的录用，名额已释放。", applicationId);
            }
        }
    }

    private void createEmployment(Application application) {
        JobPosition job = jobPositionMapper.selectById(application.getJobId());
        if (job == null) {
            throw new BizException(ResultCode.ILLEGAL_STATE, "岗位不存在，无法生成雇佣记录");
        }
        Employment existing = employmentMapper.selectOne(Wrappers.<Employment>lambdaQuery()
                .eq(Employment::getApplicationId, application.getId()).last("LIMIT 1"));
        if (existing != null) {
            return;
        }
        Employment employment = new Employment();
        employment.setApplicationId(application.getId());
        employment.setJobId(application.getJobId());
        employment.setStudentId(application.getStudentId());
        employment.setEmployerId(job.getEmployerId());
        employment.setSalaryStandard(job.getSalaryStandard());
        employment.setSettlementType(job.getSettlementType());
        employment.setStatus(STATUS_ACTIVE);
        employment.setStartTime(LocalDateTime.now());
        employmentMapper.insert(employment);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long submitAppeal(Long userId, AppealCreateRequest request) {
        Long studentId = resolveStudentId(userId);
        Application application = requireApplication(request.getApplicationId());
        if (!application.getStudentId().equals(studentId)) {
            throw new BizException(ResultCode.FORBIDDEN, "无权操作", 403);
        }
        if (!STATUS_UNIT_REJECTED.equals(application.getStatus())) {
            throw new BizException(ResultCode.ILLEGAL_STATE, "仅被单位拒绝的报名可申诉");
        }
        // 申诉时限：自审核拒绝起 7 天内
        if (application.getAuditTime() != null
                && application.getAuditTime().plusDays(APPEAL_VALID_DAYS).isBefore(LocalDateTime.now())) {
            throw new BizException(ResultCode.ILLEGAL_STATE, "已超过 7 天申诉期限");
        }
        // 同一报名仅可申诉一次
        Long appealCount = appealMapper.selectCount(Wrappers.<ApplicationAppeal>lambdaQuery()
                .eq(ApplicationAppeal::getApplicationId, request.getApplicationId()));
        if (appealCount > 0) {
            throw new BizException(ResultCode.DATA_CONFLICT, "该报名已提交过申诉，不可重复申诉");
        }
        int rows = applicationMapper.update(null, new LambdaUpdateWrapper<Application>()
                .eq(Application::getId, application.getId())
                .eq(Application::getStatus, STATUS_UNIT_REJECTED)
                .set(Application::getStatus, STATUS_APPEALING));
        if (rows == 0) {
            throw new BizException(ResultCode.DATA_CONFLICT, "报名状态已变化，请刷新后重试");
        }

        ApplicationAppeal appeal = new ApplicationAppeal();
        appeal.setApplicationId(request.getApplicationId());
        appeal.setStudentId(studentId);
        appeal.setReason(request.getReason());
        appeal.setStatus(APPEAL_OPEN);
        appeal.setDeadline(LocalDateTime.now().plusDays(APPEAL_VALID_DAYS));
        appealMapper.insert(appeal);
        messageService.notifyAdmins("APPLICATION_APPEAL", "新的报名申诉待审核",
                "学生对单位拒绝报名发起了申诉，请及时复核。", appeal.getId());
        return appeal.getId();
    }

    @Override
    public Page<AppealVO> pageAppeals(Long userId, String userType, String status, Long page, Long size) {
        var wrapper = Wrappers.<ApplicationAppeal>lambdaQuery();
        if (ROLE_STUDENT.equals(userType)) {
            wrapper.eq(ApplicationAppeal::getStudentId, resolveStudentId(userId));
        } else if (ROLE_EMPLOYER.equals(userType)) {
            wrapper.eq(ApplicationAppeal::getId, -1L); // 单位不可见
        }
        wrapper.eq(StringUtils.hasText(status), ApplicationAppeal::getStatus, status)
                .orderByDesc(ApplicationAppeal::getId);
        Page<ApplicationAppeal> paged = appealMapper.selectPage(PageUtil.of(page, size), wrapper);
        List<AppealVO> records = toAppealVOList(paged.getRecords());
        Page<AppealVO> voPage = new Page<>(paged.getCurrent(), paged.getSize(), paged.getTotal());
        voPage.setRecords(records);
        return voPage;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void auditAppeal(Long userId, AppealAuditRequest request) {
        ApplicationAppeal appeal = appealMapper.selectById(request.getAppealId());
        if (appeal == null) {
            throw new BizException(ResultCode.NOT_FOUND, "申诉不存在");
        }
        if (!APPEAL_OPEN.equals(appeal.getStatus())) {
            throw new BizException(ResultCode.ILLEGAL_STATE, "申诉已处理");
        }
        boolean approved = Boolean.TRUE.equals(request.getApproved());
        int appealRows = appealMapper.update(null, new LambdaUpdateWrapper<ApplicationAppeal>()
                .eq(ApplicationAppeal::getId, appeal.getId())
                .eq(ApplicationAppeal::getStatus, APPEAL_OPEN)
                .set(ApplicationAppeal::getAdminRemark, request.getAdminRemark())
                .set(ApplicationAppeal::getStatus, approved ? "APPROVED" : "REJECTED"));
        if (appealRows == 0) {
            throw new BizException(ResultCode.ILLEGAL_STATE, "申诉已处理");
        }

        Application application = applicationMapper.selectById(appeal.getApplicationId());
        if (application != null) {
            applicationMapper.update(null, new LambdaUpdateWrapper<Application>()
                    .eq(Application::getId, application.getId())
                    .eq(Application::getStatus, STATUS_APPEALING)
                    .set(Application::getStatus, approved ? STATUS_PENDING_REVIEW : STATUS_UNIT_REJECTED)
                    .set(approved, Application::getRejectReason, null)
                    .set(!approved, Application::getRejectReason, application.getRejectReason()));

            String jobName = jobNameOf(application.getJobId());
            if (approved) {
                messageService.notifyStudent(application.getStudentId(), "APPLICATION_APPEAL",
                        "申诉通过", "你的申诉已通过，《" + jobName + "》报名恢复待审核状态。", appeal.getId());
                JobPosition appealJob = jobPositionMapper.selectById(application.getJobId());
                if (appealJob != null) {
                    messageService.notifyEmployer(appealJob.getEmployerId(), "APPLICATION_APPEAL",
                            "学生申诉已通过，请重新审核", "《" + jobName + "》的报名申诉已通过，报名已恢复待审核，请重新处理。", application.getId());
                }
            } else {
                String remark = StringUtils.hasText(request.getAdminRemark()) ? request.getAdminRemark() : "管理员已复核";
                messageService.notifyStudent(application.getStudentId(), "APPLICATION_APPEAL",
                        "申诉未通过", "你的申诉未通过：" + remark, appeal.getId());
            }
        }
    }

    private String jobNameOf(Long jobId) {
        if (jobId == null) {
            return "岗位";
        }
        JobPosition job = jobPositionMapper.selectById(jobId);
        return job == null ? "岗位" : job.getJobName();
    }

    @Override
    @Scheduled(fixedDelay = 60000, initialDelay = 30000)
    @Transactional(rollbackFor = Exception.class)
    public int releaseExpiredConfirmations() {
        List<Application> expired = applicationMapper.selectList(Wrappers.<Application>lambdaQuery()
                .eq(Application::getStatus, STATUS_AWAIT_CONFIRM)
                .lt(Application::getConfirmDeadline, LocalDateTime.now()));
        int count = 0;
        for (Application application : expired) {
            expireOne(application);
            count++;
        }
        return count;
    }

    // ===================== 内部方法 =====================

    private void doReview(Long userId, Long applicationId, Boolean approved, String rejectReason) {
        Long employerId = resolveEmployerId(userId);
        Application application = requireApplication(applicationId);
        JobPosition job = jobPositionMapper.selectById(application.getJobId());
        if (job == null || !job.getEmployerId().equals(employerId)) {
            throw new BizException(ResultCode.FORBIDDEN, "无权审核他人单位岗位的报名", 403);
        }
        if (!STATUS_PENDING_REVIEW.equals(application.getStatus())) {
            throw new BizException(ResultCode.ILLEGAL_STATE, "仅待审核报名可被审核");
        }
        Application update = new Application();
        update.setId(applicationId);
        if (Boolean.TRUE.equals(approved)) {
            if (!STATUS_PUBLISHED.equals(job.getStatus())) {
                throw new BizException(ResultCode.ILLEGAL_STATE, "岗位已下架，无法通过报名审核");
            }
            if (application.getJobId() != null && !tryOccupySlot(application.getJobId())) {
                throw new BizException(ResultCode.DATA_CONFLICT, "岗位名额已满");
            }
            update.setStatus(STATUS_AWAIT_CONFIRM);
            update.setConfirmDeadline(LocalDateTime.now().plusHours(CONFIRM_TIMEOUT_HOURS));
            update.setAuditTime(LocalDateTime.now());
            update.setRejectReason(null);
        } else {
            if (!StringUtils.hasText(rejectReason)) {
                throw new BizException(ResultCode.BAD_REQUEST, "拒绝报名必须填写原因");
            }
            update.setStatus(STATUS_UNIT_REJECTED);
            update.setRejectReason(rejectReason);
            update.setAuditTime(LocalDateTime.now());
        }
        // 条件更新：仅 PENDING_REVIEW 可流转，并发审核时后到者失败并回滚已占名额
        LambdaUpdateWrapper<Application> guarded = new LambdaUpdateWrapper<Application>()
                .eq(Application::getId, applicationId)
                .eq(Application::getStatus, STATUS_PENDING_REVIEW)
                .set(Application::getStatus, update.getStatus())
                .set(Application::getAuditTime, update.getAuditTime())
                .set(Application::getConfirmDeadline, update.getConfirmDeadline())
                .set(Application::getRejectReason, update.getRejectReason());
        if (applicationMapper.update(null, guarded) == 0) {
            throw new BizException(ResultCode.ILLEGAL_STATE, "报名状态已变化，请刷新后重试");
        }
        if (Boolean.TRUE.equals(approved)) {
            messageService.notifyStudent(application.getStudentId(), "APPLICATION_REVIEW",
                    "报名审核通过", "你的报名《" + job.getJobName() + "》已通过审核，请在 24 小时内确认录用。", applicationId);
        } else {
            messageService.notifyStudent(application.getStudentId(), "APPLICATION_REVIEW",
                    "报名未通过", "你的报名《" + job.getJobName() + "》未通过审核：" + rejectReason, applicationId);
        }
    }

    private void expireOne(Application application) {
        int rows = applicationMapper.update(null, new LambdaUpdateWrapper<Application>()
                .eq(Application::getId, application.getId())
                .eq(Application::getStatus, STATUS_AWAIT_CONFIRM)
                .set(Application::getStatus, STATUS_CANCELLED)
                .set(Application::getConfirmTime, LocalDateTime.now()));
        if (rows > 0) {
            releaseSlot(application.getJobId());
            JobPosition job = jobPositionMapper.selectById(application.getJobId());
            String jobName = job == null ? "岗位" : job.getJobName();
            messageService.notifyStudent(application.getStudentId(), "APPLICATION", "确认超时",
                    "《" + jobName + "》的录用确认已超时，报名已自动取消，名额已释放。", application.getId());
            if (job != null) {
                messageService.notifyEmployer(job.getEmployerId(), "APPLICATION", "学生确认超时",
                        "《" + jobName + "》有学生未在 24 小时内确认录用，名额已自动释放。", application.getId());
            }
        }
    }

    private boolean tryOccupySlot(Long jobId) {
        int rows = jobPositionMapper.update(null, Wrappers.<JobPosition>lambdaUpdate()
                .setSql("hired_count = hired_count + 1")
                .eq(JobPosition::getId, jobId)
                .apply("hired_count < recruit_count"));
        return rows > 0;
    }

    private void releaseSlot(Long jobId) {
        jobPositionMapper.update(null, Wrappers.<JobPosition>lambdaUpdate()
                .setSql("hired_count = hired_count - 1")
                .eq(JobPosition::getId, jobId)
                .apply("hired_count > 0"));
    }

    private Set<Long> jobIdsOfEmployer(Long employerId) {
        return jobPositionMapper.selectList(Wrappers.<JobPosition>lambdaQuery()
                        .eq(JobPosition::getEmployerId, employerId))
                .stream().map(JobPosition::getId).collect(Collectors.toSet());
    }

    private void checkViewPermission(Long userId, String userType, Application application) {
        if (ROLE_STUDENT.equals(userType)) {
            if (!application.getStudentId().equals(resolveStudentId(userId))) {
                throw new BizException(ResultCode.FORBIDDEN, "无权查看", 403);
            }
        } else if (ROLE_EMPLOYER.equals(userType)) {
            JobPosition job = jobPositionMapper.selectById(application.getJobId());
            if (job == null || !job.getEmployerId().equals(resolveEmployerId(userId))) {
                throw new BizException(ResultCode.FORBIDDEN, "无权查看", 403);
            }
        }
    }

    private Application requireApplication(Long applicationId) {
        Application application = applicationMapper.selectById(applicationId);
        if (application == null) {
            throw new BizException(ResultCode.NOT_FOUND, "报名不存在");
        }
        return application;
    }

    private List<ApplicationVO> toVOList(List<Application> applications) {
        if (applications.isEmpty()) {
            return List.of();
        }
        Set<Long> jobIds = applications.stream().map(Application::getJobId).collect(Collectors.toSet());
        Map<Long, JobPosition> jobMap = jobPositionMapper.selectBatchIds(jobIds).stream()
                .collect(Collectors.toMap(JobPosition::getId, j -> j));
        Map<Long, String> unitNames = unitNamesOf(jobMap.values().stream().map(JobPosition::getEmployerId).collect(Collectors.toSet()));
        Set<Long> studentIds = applications.stream().map(Application::getStudentId).collect(Collectors.toSet());
        Map<Long, String> studentNames = studentNamesOf(studentIds);
        return applications.stream().map(a -> toVO(a, jobMap, unitNames, studentNames)).toList();
    }

    private ApplicationVO toVO(Application application) {
        return toVO(application, null, Map.of(), Map.of());
    }

    private ApplicationVO toVO(Application a, Map<Long, JobPosition> jobMap,
                               Map<Long, String> unitNames, Map<Long, String> studentNames) {
        ApplicationVO vo = new ApplicationVO();
        vo.setId(a.getId());
        vo.setJobId(a.getJobId());
        vo.setStudentId(a.getStudentId());
        vo.setApplyReason(a.getApplyReason());
        vo.setPersonalStrengths(a.getPersonalStrengths());
        vo.setFreeTime(a.getFreeTime());
        vo.setStatus(a.getStatus());
        vo.setRejectReason(a.getRejectReason());
        vo.setConfirmDeadline(a.getConfirmDeadline());
        vo.setConfirmTime(a.getConfirmTime());
        vo.setAuditTime(a.getAuditTime());
        vo.setCreateTime(a.getCreateTime());
        JobPosition job = jobMap == null ? null : jobMap.get(a.getJobId());
        if (job != null) {
            vo.setJobName(job.getJobName());
            vo.setSalaryStandard(job.getSalaryStandard());
            vo.setWorkLocation(job.getWorkLocation());
            vo.setUnitName(unitNames.get(job.getEmployerId()));
        }
        vo.setStudentName(studentNames.get(a.getStudentId()));
        return vo;
    }

    private List<AppealVO> toAppealVOList(List<ApplicationAppeal> appeals) {
        if (appeals.isEmpty()) {
            return List.of();
        }
        Set<Long> applicationIds = appeals.stream().map(ApplicationAppeal::getApplicationId).collect(Collectors.toSet());
        Map<Long, Application> appMap = applicationMapper.selectBatchIds(applicationIds).stream()
                .collect(Collectors.toMap(Application::getId, a -> a));
        Set<Long> jobIds = appMap.values().stream().map(Application::getJobId).collect(Collectors.toSet());
        Map<Long, JobPosition> jobMap = jobPositionMapper.selectBatchIds(jobIds).stream()
                .collect(Collectors.toMap(JobPosition::getId, j -> j));
        Set<Long> studentIds = appeals.stream().map(ApplicationAppeal::getStudentId).collect(Collectors.toSet());
        Map<Long, String> studentNames = studentNamesOf(studentIds);
        return appeals.stream().map(a -> {
            AppealVO vo = new AppealVO();
            vo.setId(a.getId());
            vo.setApplicationId(a.getApplicationId());
            vo.setStudentId(a.getStudentId());
            vo.setReason(a.getReason());
            vo.setStatus(a.getStatus());
            vo.setAdminRemark(a.getAdminRemark());
            vo.setDeadline(a.getDeadline());
            vo.setCreateTime(a.getCreateTime());
            vo.setStudentName(studentNames.get(a.getStudentId()));
            Application application = appMap.get(a.getApplicationId());
            if (application != null) {
                JobPosition job = jobMap.get(application.getJobId());
                if (job != null) {
                    vo.setJobId(job.getId());
                    vo.setJobName(job.getJobName());
                }
            }
            return vo;
        }).toList();
    }

    private Map<Long, String> unitNamesOf(Set<Long> employerIds) {
        if (employerIds.isEmpty()) {
            return Map.of();
        }
        return employerProfileMapper.selectBatchIds(employerIds).stream()
                .collect(Collectors.toMap(EmployerProfile::getId, EmployerProfile::getUnitName, (a, b) -> a));
    }

    private Map<Long, String> studentNamesOf(Set<Long> studentIds) {
        if (studentIds.isEmpty()) {
            return Map.of();
        }
        return studentProfileMapper.selectBatchIds(studentIds).stream()
                .collect(Collectors.toMap(StudentProfile::getId, StudentProfile::getName, (a, b) -> a));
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