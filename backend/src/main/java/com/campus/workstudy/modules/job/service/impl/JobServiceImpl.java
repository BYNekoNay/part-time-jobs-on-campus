package com.campus.workstudy.modules.job.service.impl;

import com.campus.workstudy.common.util.PageUtil;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.workstudy.common.context.UserContext;
import com.campus.workstudy.common.exception.BizException;
import com.campus.workstudy.common.result.ResultCode;
import com.campus.workstudy.modules.application.entity.Application;
import com.campus.workstudy.modules.application.mapper.ApplicationMapper;
import com.campus.workstudy.modules.application.service.DepositService;
import com.campus.workstudy.modules.auth.entity.EmployerProfile;
import com.campus.workstudy.modules.auth.entity.StudentProfile;
import com.campus.workstudy.modules.auth.mapper.EmployerProfileMapper;
import com.campus.workstudy.modules.auth.mapper.StudentProfileMapper;
import com.campus.workstudy.modules.job.dto.JobAuditRequest;
import com.campus.workstudy.modules.job.dto.JobBatchAuditRequest;
import com.campus.workstudy.modules.job.dto.JobCreateRequest;
import com.campus.workstudy.modules.job.dto.JobFavoriteRequest;
import com.campus.workstudy.modules.job.dto.JobQueryRequest;
import com.campus.workstudy.modules.job.dto.JobUpdateRequest;
import com.campus.workstudy.modules.job.entity.JobCategory;
import com.campus.workstudy.modules.job.entity.JobFavorite;
import com.campus.workstudy.modules.job.entity.JobPosition;
import com.campus.workstudy.modules.job.mapper.JobCategoryMapper;
import com.campus.workstudy.modules.job.mapper.JobFavoriteMapper;
import com.campus.workstudy.modules.job.mapper.JobPositionMapper;
import com.campus.workstudy.modules.job.service.JobService;
import com.campus.workstudy.modules.reputation.entity.WorkBlacklist;
import com.campus.workstudy.modules.reputation.mapper.WorkBlacklistMapper;
import com.campus.workstudy.modules.job.vo.JobFavoriteVO;
import com.campus.workstudy.modules.job.vo.JobVO;
import com.campus.workstudy.modules.notice.service.MessageService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class JobServiceImpl implements JobService {

    private static final String ROLE_ADMIN = "ADMIN";
    private static final String ROLE_EMPLOYER = "EMPLOYER";
    private static final String STATUS_PUBLISHED = "PUBLISHED";
    private static final String STATUS_PENDING_REVIEW = "PENDING_REVIEW";
    private static final String STATUS_REJECTED = "REJECTED";
    private static final String STATUS_OFFLINE = "OFFLINE";
    private static final String ACTION_APPROVE = "APPROVE";
    private static final String ACTION_REJECT = "REJECT";

    private final JobPositionMapper jobPositionMapper;
    private final JobCategoryMapper jobCategoryMapper;
    private final JobFavoriteMapper jobFavoriteMapper;
    private final ApplicationMapper applicationMapper;
    private final EmployerProfileMapper employerProfileMapper;
    private final StudentProfileMapper studentProfileMapper;
    private final DepositService depositService;
    private final MessageService messageService;
    private final WorkBlacklistMapper blacklistMapper;

    @Override
    public Page<JobVO> search(Long userId, String userType, JobQueryRequest request) {
        boolean admin = ROLE_ADMIN.equals(userType);
        boolean employerSelf = isEmployerSelf(userId, request.getEmployerId());

        com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<JobPosition> wrapper =
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<>();
        wrapper
                .and(StringUtils.hasText(request.getKeyword()), w -> w
                        .like(JobPosition::getJobName, request.getKeyword())
                        .or()
                        .like(JobPosition::getWorkContent, request.getKeyword())
                        .or()
                        .like(JobPosition::getSkillTags, request.getKeyword())
                        .or()
                        .like(JobPosition::getWorkLocation, request.getKeyword())
                        .or()
                        .like(JobPosition::getJobType, request.getKeyword()))
                .eq(request.getCategoryId() != null, JobPosition::getCategoryId, request.getCategoryId())
                .eq(StringUtils.hasText(request.getSettlementType()), JobPosition::getSettlementType, request.getSettlementType())
                .eq(request.getEmployerId() != null, JobPosition::getEmployerId, request.getEmployerId())
                .like(StringUtils.hasText(request.getWorkLocation()), JobPosition::getWorkLocation, request.getWorkLocation())
                .ge(request.getMinSalary() != null, JobPosition::getSalaryStandard, request.getMinSalary())
                .le(request.getMaxSalary() != null, JobPosition::getSalaryStandard, request.getMaxSalary());
        if (admin || employerSelf) {
            if (StringUtils.hasText(request.getStatus())) {
                wrapper.eq(JobPosition::getStatus, request.getStatus());
            }
        } else {
            wrapper.eq(JobPosition::getStatus, STATUS_PUBLISHED);
        }
        applySort(wrapper, request.getSortBy(), request.getSortDir());

        Page<JobPosition> page = jobPositionMapper.selectPage(PageUtil.of(request.getPage(), request.getSize()), wrapper);
        return toJobVOPage(page, userId, userType);
    }

    @Override
    public JobVO detail(Long userId, String userType, Long jobId) {
        JobPosition job = requireJob(jobId);
        boolean admin = ROLE_ADMIN.equals(userType);
        boolean employerSelf = isEmployerSelf(userId, job.getEmployerId());
        boolean visible = admin || employerSelf || STATUS_PUBLISHED.equals(job.getStatus());
        if (!visible && "STUDENT".equals(userType)) {
            // 学生仅可查看已发布岗位，或自己曾报名/收藏过的历史岗位详情
            Long studentId = resolveStudentId(userId);
            Long applied = applicationMapper.selectCount(new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<Application>()
                    .eq(Application::getJobId, jobId).eq(Application::getStudentId, studentId));
            Long favored = jobFavoriteMapper.selectCount(new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<JobFavorite>()
                    .eq(JobFavorite::getJobId, jobId).eq(JobFavorite::getStudentId, studentId));
            visible = applied > 0 || favored > 0;
        }
        if (!visible) {
            throw new BizException(ResultCode.FORBIDDEN, "岗位未发布或已下架", 403);
        }
        return toJobVO(job, userId, userType);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(Long userId, JobCreateRequest request) {
        validateEnums(request.getSettlementType(), request.getWorkIntensity());
        Long employerId = resolveEmployerId(userId);
        EmployerProfile employer = employerProfileMapper.selectById(employerId);
        if (employer == null || !"APPROVED".equals(employer.getStatus())) {
            throw new BizException(ResultCode.BIZ_ERROR, "单位档案未审核通过，无法发布岗位");
        }
        ensureNotBlacklisted("EMPLOYER", employerId);
        if (employer.getReputationScore() != null && employer.getReputationScore().compareTo(new java.math.BigDecimal("60")) < 0) {
            throw new BizException(ResultCode.FORBIDDEN, "单位信誉分低于 60 分，暂限制发布岗位", 403);
        }
        requireCategory(request.getCategoryId());

        JobPosition job = new JobPosition();
        applyCreate(job, request, employerId);
        job.setStatus(STATUS_PENDING_REVIEW);
        job.setHiredCount(0);
        jobPositionMapper.insert(job);

        depositService.payForJob(employerId, userId, job);
        jobPositionMapper.updateById(job);
        messageService.notifyAdmins("JOB", "新岗位待审核", "单位《" + employer.getUnitName() + "》提交了岗位《" + job.getJobName() + "》，请及时审核。", job.getId());
        return job.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long userId, Long jobId, JobUpdateRequest request) {
        validateEnums(request.getSettlementType(), request.getWorkIntensity());
        JobPosition job = requireOwnedJob(userId, jobId);
        // 仅待审核/已驳回岗位可修改，已发布岗位应先下架
        if (!STATUS_PENDING_REVIEW.equals(job.getStatus()) && !STATUS_REJECTED.equals(job.getStatus())) {
            throw new BizException(ResultCode.ILLEGAL_STATE, "仅待审核或已驳回的岗位可修改");
        }
        requireCategory(request.getCategoryId());
        java.math.BigDecimal oldDeposit = job.getDepositAmount() == null ? java.math.BigDecimal.ZERO : job.getDepositAmount();
        Long employerId = job.getEmployerId();
        applyCreate(job, request, employerId);
        java.math.BigDecimal newDeposit = depositService.calcJobDeposit(employerId, job);
        int diff = newDeposit.compareTo(oldDeposit);
        if (diff != 0) {
            java.math.BigDecimal delta = newDeposit.subtract(oldDeposit).abs();
            String biz = "JOB_UPDATE_" + jobId + "_" + System.currentTimeMillis();
            if (diff > 0) {
                depositService.adjust(userId, employerId, "PAID", delta, biz, "岗位调整补缴保证金：" + job.getJobName());
            } else {
                depositService.adjust(userId, employerId, "REFUNDED", delta, biz, "岗位调整退还保证金差额：" + job.getJobName());
            }
            job.setDepositAmount(newDeposit);
        }
        job.setStatus(STATUS_PENDING_REVIEW);
        job.setRejectReason(null);
        if (job.getVersion() == null) {
            job.setVersion(0);
        }
        int rows = jobPositionMapper.update(job, new LambdaUpdateWrapper<JobPosition>()
                .eq(JobPosition::getId, jobId)
                .in(JobPosition::getStatus, STATUS_PENDING_REVIEW, STATUS_REJECTED));
        if (rows == 0) {
            throw new BizException(ResultCode.DATA_CONFLICT, "岗位状态已变化，请刷新后重试");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void offline(Long userId, Long jobId) {
        JobPosition job = requireOwnedJob(userId, jobId);
        if (!STATUS_PUBLISHED.equals(job.getStatus())) {
            throw new BizException(ResultCode.ILLEGAL_STATE, "仅已发布岗位可下架");
        }
        int rows = jobPositionMapper.update(null, new LambdaUpdateWrapper<JobPosition>()
                .eq(JobPosition::getId, jobId)
                .eq(JobPosition::getStatus, STATUS_PUBLISHED)
                .set(JobPosition::getStatus, STATUS_OFFLINE)
                .setSql("version = COALESCE(version, 0) + 1"));
        if (rows == 0) {
            throw new BizException(ResultCode.ILLEGAL_STATE, "岗位状态已变化，请刷新后重试");
        }
        // 处理在途报名：待审核/待学生确认/申诉中的报名取消，释放已预占名额并通知学生
        List<Application> inFlight = applicationMapper.selectList(new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<Application>()
                .eq(Application::getJobId, jobId)
                .in(Application::getStatus, List.of("PENDING_REVIEW", "AWAIT_STUDENT_CONFIRM", "APPEALING")));
        for (Application app : inFlight) {
            int cancelled = applicationMapper.update(null, new LambdaUpdateWrapper<Application>()
                    .eq(Application::getId, app.getId())
                    .eq(Application::getStatus, app.getStatus())
                    .set(Application::getStatus, "CANCELLED"));
            if (cancelled > 0) {
                if ("AWAIT_STUDENT_CONFIRM".equals(app.getStatus())) {
                    releaseSlot(jobId);
                }
                messageService.notifyStudent(app.getStudentId(), "JOB", "岗位已下架，报名已取消",
                        "你报名的岗位《" + job.getJobName() + "》已下架，报名已取消，可重新选择其他岗位。", jobId);
            }
        }
        // 通知收藏该岗位的学生
        List<JobFavorite> favs = jobFavoriteMapper.selectList(new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<JobFavorite>()
                .eq(JobFavorite::getJobId, jobId));
        for (JobFavorite fav : favs) {
            messageService.notifyStudent(fav.getStudentId(), "JOB", "收藏岗位已下架",
                    "你收藏的岗位《" + job.getJobName() + "》已下架。", jobId);
        }
        // 无在岗人员时下架退还该岗位保证金，仅条件清零金额不写回旧状态
        if ((job.getHiredCount() == null || job.getHiredCount() == 0)
                && job.getDepositAmount() != null && job.getDepositAmount().signum() > 0) {
            depositService.adjust(userId, job.getEmployerId(), "REFUNDED", job.getDepositAmount(),
                    "JOB_OFFLINE_" + jobId, "岗位下架退还保证金：" + job.getJobName());
            jobPositionMapper.update(null, new LambdaUpdateWrapper<JobPosition>()
                    .eq(JobPosition::getId, jobId)
                    .eq(JobPosition::getStatus, STATUS_OFFLINE)
                    .set(JobPosition::getDepositAmount, java.math.BigDecimal.ZERO));
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long userId, Long jobId) {
        JobPosition job = requireOwnedJob(userId, jobId);
        if (!STATUS_PENDING_REVIEW.equals(job.getStatus()) && !STATUS_REJECTED.equals(job.getStatus())
                && !STATUS_OFFLINE.equals(job.getStatus())) {
            throw new BizException(ResultCode.ILLEGAL_STATE, "仅待审核、已驳回或已下架岗位可删除");
        }
        Long active = applicationMapper.selectCount(new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<Application>()
                .eq(Application::getJobId, jobId)
                .in(Application::getStatus, List.of("PENDING_REVIEW", "AWAIT_STUDENT_CONFIRM", "ACTIVE", "APPEALING")));
        if (active > 0) {
            throw new BizException(ResultCode.DATA_CONFLICT, "该岗位存在在途报名或生效雇佣，无法删除");
        }
        if (job.getDepositAmount() != null && job.getDepositAmount().signum() > 0) {
            depositService.adjust(userId, job.getEmployerId(), "REFUNDED", job.getDepositAmount(),
                    "JOB_DELETE_" + jobId, "岗位删除退还保证金：" + job.getJobName());
        }
        int rows = jobPositionMapper.delete(new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<JobPosition>()
                .eq(JobPosition::getId, jobId)
                .in(JobPosition::getStatus, STATUS_PENDING_REVIEW, STATUS_REJECTED, STATUS_OFFLINE));
        if (rows == 0) {
            throw new BizException(ResultCode.ILLEGAL_STATE, "岗位状态已变化，请刷新后重试");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void audit(Long userId, JobAuditRequest request) {
        doAudit(userId, request.getJobId(), request.getAction(), request.getRejectReason());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int batchAudit(Long userId, JobBatchAuditRequest request) {
        if (request.getJobIds() == null || request.getJobIds().isEmpty()) {
            throw new BizException(ResultCode.BAD_REQUEST, "岗位id列表不能为空");
        }
        if (request.getJobIds().size() > 100) {
            throw new BizException(ResultCode.BAD_REQUEST, "单次批量审核最多 100 条");
        }
        List<Long> jobIds = request.getJobIds().stream().distinct().toList();
        int count = 0;
        for (Long jobId : jobIds) {
            doAudit(userId, jobId, request.getAction(), request.getRejectReason());
            count++;
        }
        return count;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void favorite(Long userId, JobFavoriteRequest request) {
        Long studentId = resolveStudentId(userId);
        requireJob(request.getJobId());
        Long exists = jobFavoriteMapper.selectCount(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<JobFavorite>()
                        .eq(JobFavorite::getStudentId, studentId)
                        .eq(JobFavorite::getJobId, request.getJobId()));
        if (exists > 0) {
            throw new BizException(ResultCode.DATA_CONFLICT, "已收藏该岗位");
        }
        JobFavorite favorite = new JobFavorite();
        favorite.setStudentId(studentId);
        favorite.setJobId(request.getJobId());
        jobFavoriteMapper.insert(favorite);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void unfavorite(Long userId, Long favoriteId) {
        Long studentId = resolveStudentId(userId);
        JobFavorite favorite = jobFavoriteMapper.selectById(favoriteId);
        if (favorite == null || !favorite.getStudentId().equals(studentId)) {
            throw new BizException(ResultCode.NOT_FOUND, "收藏不存在");
        }
        jobFavoriteMapper.hardDelete(favoriteId, studentId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void unfavoriteByJob(Long userId, Long jobId) {
        Long studentId = resolveStudentId(userId);
        jobFavoriteMapper.hardDeleteByJob(jobId, studentId);
    }

    @Override
    public Page<JobFavoriteVO> myFavorites(Long userId, Long page, Long size) {
        Long studentId = resolveStudentId(userId);
        Page<JobFavorite> favPage = jobFavoriteMapper.selectPage(PageUtil.of(page, size),
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<JobFavorite>()
                        .eq(JobFavorite::getStudentId, studentId)
                        .orderByDesc(JobFavorite::getId));

        List<JobFavoriteVO> records = collectFavoriteVO(favPage.getRecords());
        Page<JobFavoriteVO> voPage = new Page<>(favPage.getCurrent(), favPage.getSize(), favPage.getTotal());
        voPage.setRecords(records);
        return voPage;
    }

    // ===================== 内部方法 =====================

    private void doAudit(Long userId, Long jobId, String action, String rejectReason) {
        JobPosition job = requireJob(jobId);
        if (!STATUS_PENDING_REVIEW.equals(job.getStatus())) {
            throw new BizException(ResultCode.ILLEGAL_STATE, "仅待审核岗位可审核");
        }
        String targetStatus;
        String reason = null;
        if (ACTION_APPROVE.equalsIgnoreCase(action)) {
            targetStatus = STATUS_PUBLISHED;
        } else if (ACTION_REJECT.equalsIgnoreCase(action)) {
            if (!StringUtils.hasText(rejectReason)) {
                throw new BizException(ResultCode.BAD_REQUEST, "驳回必须填写原因");
            }
            targetStatus = STATUS_REJECTED;
            reason = rejectReason;
        } else {
            throw new BizException(ResultCode.BAD_REQUEST, "审核结果仅支持 APPROVE/REJECT");
        }
        // 条件更新，防止重复审核
        int rows = jobPositionMapper.update(null, new LambdaUpdateWrapper<JobPosition>()
                .eq(JobPosition::getId, jobId)
                .eq(JobPosition::getStatus, STATUS_PENDING_REVIEW)
                .set(JobPosition::getStatus, targetStatus)
                .set(JobPosition::getRejectReason, reason)
                .setSql("version = COALESCE(version, 0) + 1"));
        if (rows == 0) {
            throw new BizException(ResultCode.ILLEGAL_STATE, "岗位状态已变化，请刷新后重试");
        }
        // 审核驳回退还该岗位保证金
        if (ACTION_REJECT.equalsIgnoreCase(action)
                && job.getDepositAmount() != null && job.getDepositAmount().signum() > 0) {
            depositService.adjust(userId, job.getEmployerId(), "REFUNDED", job.getDepositAmount(),
                    "JOB_REJECT_" + jobId, "岗位审核驳回退还保证金：" + job.getJobName());
            jobPositionMapper.update(null, new LambdaUpdateWrapper<JobPosition>()
                    .eq(JobPosition::getId, jobId)
                    .set(JobPosition::getDepositAmount, java.math.BigDecimal.ZERO));
        }
        messageService.notifyEmployer(job.getEmployerId(), "JOB", "岗位审核结果",
                ACTION_APPROVE.equalsIgnoreCase(action)
                        ? "你的岗位《" + job.getJobName() + "》已通过审核并发布。"
                        : "你的岗位《" + job.getJobName() + "》被驳回：" + reason,
                jobId);
    }

    private void applyCreate(JobPosition job, JobCreateRequest req, Long employerId) {
        job.setEmployerId(employerId);
        job.setCategoryId(req.getCategoryId());
        job.setJobName(req.getJobName());
        job.setJobType(req.getJobType());
        job.setWorkContent(req.getWorkContent());
        job.setWorkLocation(req.getWorkLocation());
        job.setWorkTimeDesc(req.getWorkTimeDesc());
        job.setRecruitCount(req.getRecruitCount());
        job.setSalaryStandard(req.getSalaryStandard());
        job.setSettlementType(req.getSettlementType());
        job.setRequirements(req.getRequirements());
        job.setSuitableMajor(req.getSuitableMajor());
        job.setSkillTags(req.getSkillTags());
        job.setWorkIntensity(req.getWorkIntensity());
        job.setEnvDescription(req.getEnvDescription());
        job.setGenderNote(req.getGenderNote());
    }

    private void requireCategory(Long categoryId) {
        JobCategory category = jobCategoryMapper.selectById(categoryId);
        if (category == null) {
            throw new BizException(ResultCode.NOT_FOUND, "岗位分类不存在");
        }
    }

    private void validateEnums(String settlementType, String workIntensity) {
        if (!"HOURLY".equals(settlementType) && !"PER_SHIFT".equals(settlementType)) {
            throw new BizException(ResultCode.BAD_REQUEST, "结算方式仅支持 HOURLY/PER_SHIFT");
        }
        if (StringUtils.hasText(workIntensity)
                && !"LOW".equals(workIntensity) && !"MEDIUM".equals(workIntensity) && !"HIGH".equals(workIntensity)) {
            throw new BizException(ResultCode.BAD_REQUEST, "工作强度仅支持 LOW/MEDIUM/HIGH");
        }
    }

    private JobPosition requireJob(Long jobId) {
        JobPosition job = jobPositionMapper.selectById(jobId);
        if (job == null) {
            throw new BizException(ResultCode.NOT_FOUND, "岗位不存在");
        }
        return job;
    }

    private JobPosition requireOwnedJob(Long userId, Long jobId) {
        JobPosition job = requireJob(jobId);
        Long employerId = resolveEmployerId(userId);
        if (!job.getEmployerId().equals(employerId)) {
            throw new BizException(ResultCode.FORBIDDEN, "无权操作其他单位岗位", 403);
        }
        return job;
    }

    private Long resolveEmployerId(Long userId) {
        EmployerProfile profile = employerProfileMapper.selectOne(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<EmployerProfile>()
                        .eq(EmployerProfile::getUserId, userId));
        if (profile == null) {
            throw new BizException(ResultCode.NOT_FOUND, "单位档案不存在");
        }
        return profile.getId();
    }

    private Long resolveStudentId(Long userId) {
        StudentProfile profile = studentProfileMapper.selectOne(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<StudentProfile>()
                        .eq(StudentProfile::getUserId, userId));
        if (profile == null) {
            throw new BizException(ResultCode.NOT_FOUND, "学生档案不存在");
        }
        return profile.getId();
    }

    private boolean isEmployerSelf(Long userId, Long employerId) {
        if (!ROLE_EMPLOYER.equals(UserContext.userType())) {
            return false;
        }
        if (employerId == null) {
            return false;
        }
        return employerId.equals(resolveEmployerId(userId));
    }

    private Page<JobVO> toJobVOPage(Page<JobPosition> page, Long userId, String userType) {
        List<JobVO> records = toJobVOList(page.getRecords(), userId, userType);
        Page<JobVO> voPage = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        voPage.setRecords(records);
        return voPage;
    }

    private List<JobVO> toJobVOList(List<JobPosition> jobs, Long userId, String userType) {
        if (jobs.isEmpty()) {
            return List.of();
        }
        Map<Long, String> categoryNames = categoryNamesOf(jobs);
        Map<Long, String> unitNames = unitNamesOf(jobs);
        Set<Long> favorited = favoritedJobIds(userId, userType, jobs);
        Map<Long, String> applyStatus = applyStatusOf(userId, userType, jobs);

        Long employerSelfId = ROLE_EMPLOYER.equals(userType) ? resolveEmployerId(userId) : null;
        return jobs.stream().map(job -> {
            JobVO vo = toBasicVO(job, categoryNames, unitNames);
            boolean privileged = ROLE_ADMIN.equals(userType)
                    || (employerSelfId != null && employerSelfId.equals(job.getEmployerId()));
            hideSensitive(vo, privileged);
            vo.setFavorite(favorited.contains(job.getId()));
            vo.setApplyStatus(applyStatus.get(job.getId()));
            return vo;
        }).toList();
    }

    private JobVO toJobVO(JobPosition job, Long userId, String userType) {
        Map<Long, String> categoryNames = categoryNamesOf(List.of(job));
        Map<Long, String> unitNames = unitNamesOf(List.of(job));
        Set<Long> favorited = favoritedJobIds(userId, userType, List.of(job));
        Map<Long, String> applyStatus = applyStatusOf(userId, userType, List.of(job));

        JobVO vo = toBasicVO(job, categoryNames, unitNames);
        boolean privileged = ROLE_ADMIN.equals(userType)
                || (ROLE_EMPLOYER.equals(userType) && job.getEmployerId().equals(resolveEmployerId(userId)));
        hideSensitive(vo, privileged);
        vo.setFavorite(favorited.contains(job.getId()));
        vo.setApplyStatus(applyStatus.get(job.getId()));
        return vo;
    }

    private JobVO toBasicVO(JobPosition job, Map<Long, String> categoryNames, Map<Long, String> unitNames) {
        JobVO vo = new JobVO();
        vo.setId(job.getId());
        vo.setEmployerId(job.getEmployerId());
        vo.setCategoryId(job.getCategoryId());
        vo.setJobName(job.getJobName());
        vo.setJobType(job.getJobType());
        vo.setWorkContent(job.getWorkContent());
        vo.setWorkLocation(job.getWorkLocation());
        vo.setWorkTimeDesc(job.getWorkTimeDesc());
        vo.setRecruitCount(job.getRecruitCount());
        vo.setHiredCount(job.getHiredCount());
        vo.setSalaryStandard(job.getSalaryStandard());
        vo.setSettlementType(job.getSettlementType());
        vo.setRequirements(job.getRequirements());
        vo.setSuitableMajor(job.getSuitableMajor());
        vo.setSkillTags(job.getSkillTags());
        vo.setWorkIntensity(job.getWorkIntensity());
        vo.setEnvDescription(job.getEnvDescription());
        vo.setGenderNote(job.getGenderNote());
        vo.setDepositAmount(job.getDepositAmount());
        vo.setStatus(job.getStatus());
        vo.setRejectReason(job.getRejectReason());
        vo.setVersion(job.getVersion());
        vo.setCreateTime(job.getCreateTime());
        vo.setCategoryName(categoryNames.get(job.getCategoryId()));
        vo.setUnitName(unitNames.get(job.getEmployerId()));
        return vo;
    }

    private Map<Long, String> categoryNamesOf(List<JobPosition> jobs) {
        Set<Long> categoryIds = jobs.stream().map(JobPosition::getCategoryId).collect(Collectors.toSet());
        if (categoryIds.isEmpty()) {
            return Map.of();
        }
        return jobCategoryMapper.selectBatchIds(categoryIds).stream()
                .collect(Collectors.toMap(JobCategory::getId, JobCategory::getCategoryName, (a, b) -> a));
    }

    private Map<Long, String> unitNamesOf(List<JobPosition> jobs) {
        Set<Long> employerIds = jobs.stream().map(JobPosition::getEmployerId).collect(Collectors.toSet());
        if (employerIds.isEmpty()) {
            return Map.of();
        }
        return employerProfileMapper.selectBatchIds(employerIds).stream()
                .collect(Collectors.toMap(EmployerProfile::getId, EmployerProfile::getUnitName, (a, b) -> a));
    }

    private Set<Long> favoritedJobIds(Long userId, String userType, List<JobPosition> jobs) {
        if (!"STUDENT".equals(userType) || jobs.isEmpty()) {
            return Set.of();
        }
        Long studentId = resolveStudentId(userId);
        Set<Long> jobIds = jobs.stream().map(JobPosition::getId).collect(Collectors.toSet());
        return jobFavoriteMapper.selectList(
                        new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<JobFavorite>()
                                .eq(JobFavorite::getStudentId, studentId)
                                .in(JobFavorite::getJobId, jobIds))
                .stream().map(JobFavorite::getJobId).collect(Collectors.toSet());
    }

    private Map<Long, String> applyStatusOf(Long userId, String userType, List<JobPosition> jobs) {
        if (!"STUDENT".equals(userType) || jobs.isEmpty()) {
            return Map.of();
        }
        Long studentId = resolveStudentId(userId);
        Set<Long> jobIds = jobs.stream().map(JobPosition::getId).collect(Collectors.toSet());
        return applicationMapper.selectList(
                        new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<
                                com.campus.workstudy.modules.application.entity.Application>()
                                .eq(com.campus.workstudy.modules.application.entity.Application::getStudentId, studentId)
                                .in(com.campus.workstudy.modules.application.entity.Application::getJobId, jobIds)
                                .orderByDesc(com.campus.workstudy.modules.application.entity.Application::getId))
                .stream().collect(Collectors.toMap(
                        com.campus.workstudy.modules.application.entity.Application::getJobId,
                        com.campus.workstudy.modules.application.entity.Application::getStatus,
                        (a, b) -> a));
    }

    private List<JobFavoriteVO> collectFavoriteVO(List<JobFavorite> favorites) {
        if (favorites.isEmpty()) {
            return List.of();
        }
        Set<Long> jobIds = favorites.stream().map(JobFavorite::getJobId).collect(Collectors.toSet());
        Map<Long, JobPosition> jobMap = jobPositionMapper.selectBatchIds(jobIds).stream()
                .collect(Collectors.toMap(JobPosition::getId, Function.identity()));
        Map<Long, String> unitNames = unitNamesOf(jobMap.values().stream().toList());
        return favorites.stream().map(fav -> {
            JobPosition job = jobMap.get(fav.getJobId());
            JobFavoriteVO vo = new JobFavoriteVO();
            vo.setFavoriteId(fav.getId());
            if (job != null) {
                vo.setJobId(job.getId());
                vo.setJobName(job.getJobName());
                vo.setUnitName(unitNames.get(job.getEmployerId()));
                vo.setWorkLocation(job.getWorkLocation());
                vo.setWorkTimeDesc(job.getWorkTimeDesc());
                vo.setSalaryStandard(job.getSalaryStandard());
                vo.setSettlementType(job.getSettlementType());
                vo.setRecruitCount(job.getRecruitCount());
                vo.setHiredCount(job.getHiredCount());
                vo.setStatus(job.getStatus());
            }
            return vo;
        }).toList();
    }

    private void hideSensitive(JobVO vo, boolean privileged) {
        if (!privileged) {
            vo.setDepositAmount(null);
            vo.setRejectReason(null);
            vo.setVersion(null);
        }
    }

    private void ensureNotBlacklisted(String targetType, Long targetId) {
        Long count = blacklistMapper.selectCount(Wrappers.<WorkBlacklist>lambdaQuery()
                .eq(WorkBlacklist::getTargetType, targetType)
                .eq(WorkBlacklist::getTargetId, targetId)
                .eq(WorkBlacklist::getStatus, "ACTIVE")
                .and(w -> w.isNull(WorkBlacklist::getReleaseTime).or().gt(WorkBlacklist::getReleaseTime, java.time.LocalDateTime.now())));
        if (count != null && count > 0) {
            throw new BizException(ResultCode.FORBIDDEN, "账号已被列入黑名单，暂限制相关操作", 403);
        }
    }

    private void releaseSlot(Long jobId) {
        jobPositionMapper.update(null, new LambdaUpdateWrapper<JobPosition>()
                .eq(JobPosition::getId, jobId)
                .gt(JobPosition::getHiredCount, 0)
                .setSql("hired_count = hired_count - 1"));
    }

    private void applySort(com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<JobPosition> wrapper,                           String sortBy, String sortDir) {
        boolean asc = "asc".equalsIgnoreCase(sortDir);
        if (sortBy == null) {
            wrapper.orderByDesc(JobPosition::getCreateTime).orderByDesc(JobPosition::getId);
            return;
        }
        switch (sortBy) {
            case "salaryStandard" -> {
                if (asc) {
                    wrapper.orderByAsc(JobPosition::getSalaryStandard);
                } else {
                    wrapper.orderByDesc(JobPosition::getSalaryStandard);
                }
            }
            case "createTime" -> {
                if (asc) {
                    wrapper.orderByAsc(JobPosition::getCreateTime);
                } else {
                    wrapper.orderByDesc(JobPosition::getCreateTime);
                }
            }
            default -> wrapper.orderByDesc(JobPosition::getCreateTime).orderByDesc(JobPosition::getId);
        }
    }
}

