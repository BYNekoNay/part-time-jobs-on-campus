package com.campus.workstudy.modules.reputation.service.impl;

import com.campus.workstudy.common.util.PageUtil;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.workstudy.common.exception.BizException;
import com.campus.workstudy.common.result.ResultCode;
import com.campus.workstudy.modules.application.entity.Employment;
import com.campus.workstudy.modules.application.mapper.EmploymentMapper;
import com.campus.workstudy.modules.auth.entity.EmployerProfile;
import com.campus.workstudy.modules.auth.entity.StudentProfile;
import com.campus.workstudy.modules.auth.mapper.EmployerProfileMapper;
import com.campus.workstudy.modules.auth.mapper.StudentProfileMapper;
import com.campus.workstudy.modules.job.entity.JobPosition;
import com.campus.workstudy.modules.job.mapper.JobPositionMapper;
import com.campus.workstudy.modules.notice.service.MessageService;
import com.campus.workstudy.modules.reputation.dto.ArbitrationAuditRequest;
import com.campus.workstudy.modules.reputation.dto.ArbitrationCreateRequest;
import com.campus.workstudy.modules.reputation.dto.EvaluationCreateRequest;
import com.campus.workstudy.modules.reputation.dto.EvaluationInvalidRequest;
import com.campus.workstudy.modules.reputation.entity.WorkArbitration;
import com.campus.workstudy.modules.reputation.entity.WorkReputationEvaluation;
import com.campus.workstudy.modules.reputation.entity.WorkReputationScore;
import com.campus.workstudy.modules.reputation.mapper.WorkArbitrationMapper;
import com.campus.workstudy.modules.reputation.mapper.WorkReputationEvaluationMapper;
import com.campus.workstudy.modules.reputation.mapper.WorkReputationScoreMapper;
import com.campus.workstudy.modules.reputation.service.ReputationService;
import com.campus.workstudy.modules.reputation.vo.ArbitrationVO;
import com.campus.workstudy.modules.reputation.vo.EvaluationVO;
import com.campus.workstudy.modules.reputation.vo.ReputationRecordVO;
import com.campus.workstudy.modules.reputation.vo.ReputationVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ReputationServiceImpl implements ReputationService {

    private static final String ROLE_STUDENT = "STUDENT";
    private static final String ROLE_EMPLOYER = "EMPLOYER";

    private static final String EVAL_VALID = "VALID";
    private static final String EVAL_INVALID = "INVALID";
    private static final String EVAL_UNDER_ARBITRATION = "UNDER_ARBITRATION";

    private static final String ARB_PENDING = "PENDING_REVIEW";
    private static final String ARB_APPROVED = "APPROVED";
    private static final String ARB_REJECTED = "REJECTED";

    // 信誉分影响
    private static final BigDecimal SCORE_GOOD = new BigDecimal("2.00");
    private static final BigDecimal SCORE_ZERO = BigDecimal.ZERO;
    private static final BigDecimal SCORE_BAD = new BigDecimal("-3.00");

    private static final String CHANGE_EVALUATION = "EVALUATION";
    private static final String CHANGE_ARBITRATION_PASS = "ARBITRATION_PASS";
    private static final String CHANGE_ADMIN_ADJUST = "ADMIN_ADJUST";

    private final WorkReputationEvaluationMapper evaluationMapper;
    private final WorkReputationScoreMapper scoreMapper;
    private final WorkArbitrationMapper arbitrationMapper;
    private final EmploymentMapper employmentMapper;
    private final JobPositionMapper jobPositionMapper;
    private final StudentProfileMapper studentProfileMapper;
    private final EmployerProfileMapper employerProfileMapper;
    private final MessageService messageService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createEvaluation(Long userId, EvaluationCreateRequest request) {
        Employment employment = employmentMapper.selectById(request.getEmploymentId());
        if (employment == null) {
            throw new BizException(ResultCode.NOT_FOUND, "雇佣记录不存在");
        }
        Long studentId = employment.getStudentId();
        Long employerId = employment.getEmployerId();
        if (!"COMPLETED".equals(employment.getStatus()) && !"EXITED".equals(employment.getStatus())) {
            throw new BizException(ResultCode.ILLEGAL_STATE, "雇佣结束后才可进行信誉评价");
        }

        // 识别评价方与目标
        Long evaluatorStudent = tryResolveStudent(userId);
        Long evaluatorEmployer = tryResolveEmployer(userId);
        String evaluatorType;
        Long evaluatorId;
        Long targetId;
        String targetType;
        Integer avg;
        if (evaluatorStudent != null && studentId.equals(evaluatorStudent)) {
            evaluatorType = ROLE_STUDENT;
            evaluatorId = studentId;
            targetType = "EMPLOYER";
            targetId = employerId;
            avg = avgOf(request.getDimWorkArrange(), request.getDimSalaryTimely(),
                    request.getDimEnvironment(), request.getDimCommunication());
        } else if (evaluatorEmployer != null && employerId.equals(evaluatorEmployer)) {
            evaluatorType = ROLE_EMPLOYER;
            evaluatorId = employerId;
            targetType = ROLE_STUDENT;
            targetId = studentId;
            avg = avgOf(request.getDimAttitude(), request.getDimAttendance(), request.getDimQuality());
        } else {
            throw new BizException(ResultCode.FORBIDDEN, "无权评价该雇佣", 403);
        }

        WorkReputationEvaluation exists = evaluationMapper.selectOne(
                Wrappers.<WorkReputationEvaluation>lambdaQuery()
                        .eq(WorkReputationEvaluation::getEmploymentId, employment.getId())
                        .eq(WorkReputationEvaluation::getEvaluatorType, evaluatorType)
                        .eq(WorkReputationEvaluation::getEvaluatorId, evaluatorId)
                        .last("LIMIT 1"));
        if (exists != null) {
            throw new BizException(ResultCode.DATA_CONFLICT, "同一方对本次雇佣仅可评价一次");
        }

        WorkReputationEvaluation evaluation = new WorkReputationEvaluation();
        evaluation.setEmploymentId(employment.getId());
        evaluation.setEvaluatorType(evaluatorType);
        evaluation.setEvaluatorId(evaluatorId);
        evaluation.setTargetId(targetId);
        evaluation.setDimWorkArrange(request.getDimWorkArrange());
        evaluation.setDimSalaryTimely(request.getDimSalaryTimely());
        evaluation.setDimEnvironment(request.getDimEnvironment());
        evaluation.setDimCommunication(request.getDimCommunication());
        evaluation.setDimAttitude(request.getDimAttitude());
        evaluation.setDimAttendance(request.getDimAttendance());
        evaluation.setDimQuality(request.getDimQuality());
        evaluation.setContent(request.getContent());
        evaluation.setStatus(EVAL_VALID);
        evaluationMapper.insert(evaluation);

        BigDecimal change = reputationDelta(avg);
        applyScoreChange(targetType, targetId, change, CHANGE_EVALUATION, evaluation.getId(),
                buildChangeReason(evaluatorType, "完成评价"));
        if (messageService != null) {
            String title = "收到新评价";
            String content = "你收到一条新的信誉评价：" + (request.getContent() == null ? "无文字评价" : request.getContent());
            if ("STUDENT".equals(targetType)) {
                messageService.notifyStudent(targetId, "REPUTATION", title, content, evaluation.getId());
            } else {
                messageService.notifyEmployer(targetId, "REPUTATION", title, content, evaluation.getId());
            }
        }
        return evaluation.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void invalidateEvaluation(Long userId, Long evaluationId, EvaluationInvalidRequest request) {
        WorkReputationEvaluation evaluation = evaluationMapper.selectById(evaluationId);
        if (evaluation == null) {
            throw new BizException(ResultCode.NOT_FOUND, "评价不存在");
        }
        if (!EVAL_VALID.equals(evaluation.getStatus())) {
            throw new BizException(ResultCode.ILLEGAL_STATE, "仅有效评价可标记无效");
        }
        // 条件更新：只有 VALID → INVALID 成功时才冲销信誉分，避免重复冲销
        int changed = evaluationMapper.update(null, new LambdaUpdateWrapper<WorkReputationEvaluation>()
                .eq(WorkReputationEvaluation::getId, evaluation.getId())
                .eq(WorkReputationEvaluation::getStatus, EVAL_VALID)
                .set(WorkReputationEvaluation::getStatus, EVAL_INVALID)
                .set(WorkReputationEvaluation::getInvalidReason, request.getInvalidReason()));
        if (changed == 0) {
            throw new BizException(ResultCode.DATA_CONFLICT, "评价状态已变化，请刷新后重试");
        }
        String targetType = "EMPLOYER".equals(evaluation.getEvaluatorType()) ? ROLE_STUDENT : "EMPLOYER";
        BigDecimal original = appliedDeltaOf(targetType, evaluation.getTargetId(), evaluation.getId(), reputationDeltaOf(evaluation));
        // 撤销评价对信誉的影响（按首次实际生效分值冲销，避免边界钳制漂移）
        applyScoreChange(targetType, evaluation.getTargetId(), original.negate(),
                CHANGE_ADMIN_ADJUST, evaluation.getId(), "管理员标记评价无效：" + request.getInvalidReason());
    }

    @Override
    public Page<EvaluationVO> pageEvaluations(Long userId, String userType, String status, Long page, Long size) {
        var wrapper = Wrappers.<WorkReputationEvaluation>lambdaQuery();
        if (ROLE_STUDENT.equals(userType)) {
            // 学生作为被评价方：评价方必须为单位，避免与单位 id 空间重叠串看
            wrapper.eq(WorkReputationEvaluation::getEvaluatorType, ROLE_EMPLOYER)
                    .eq(WorkReputationEvaluation::getTargetId, tryResolveStudent(userId));
        } else if (ROLE_EMPLOYER.equals(userType)) {
            wrapper.eq(WorkReputationEvaluation::getEvaluatorType, ROLE_STUDENT)
                    .eq(WorkReputationEvaluation::getTargetId, tryResolveEmployer(userId));
        }
        wrapper.eq(StringUtils.hasText(status), WorkReputationEvaluation::getStatus, status)
                .orderByDesc(WorkReputationEvaluation::getId);
        Page<WorkReputationEvaluation> paged = evaluationMapper.selectPage(PageUtil.of(page, size), wrapper);
        Page<EvaluationVO> voPage = new Page<>(paged.getCurrent(), paged.getSize(), paged.getTotal());
        voPage.setRecords(toEvaluationVOList(paged.getRecords()));
        return voPage;
    }

    @Override
    public Page<ArbitrationVO> pageArbitrations(Long userId, String userType, String status, Long page, Long size) {
        var wrapper = Wrappers.<WorkArbitration>lambdaQuery();
        if (ROLE_STUDENT.equals(userType)) {
            wrapper.eq(WorkArbitration::getApplicantType, ROLE_STUDENT)
                    .eq(WorkArbitration::getApplicantId, tryResolveStudent(userId));
        } else if (ROLE_EMPLOYER.equals(userType)) {
            wrapper.eq(WorkArbitration::getApplicantType, ROLE_EMPLOYER)
                    .eq(WorkArbitration::getApplicantId, tryResolveEmployer(userId));
        }
        wrapper.eq(StringUtils.hasText(status), WorkArbitration::getStatus, status)
                .orderByDesc(WorkArbitration::getId);
        Page<WorkArbitration> paged = arbitrationMapper.selectPage(PageUtil.of(page, size), wrapper);
        Page<ArbitrationVO> voPage = new Page<>(paged.getCurrent(), paged.getSize(), paged.getTotal());
        voPage.setRecords(toArbitrationVOList(paged.getRecords()));
        return voPage;
    }

    @Override
    public ReputationVO myReputation(Long userId, String userType) {
        if (ROLE_STUDENT.equals(userType)) {
            return buildReputation("STUDENT", tryResolveStudent(userId));
        }
        return buildReputation("EMPLOYER", tryResolveEmployer(userId));
    }

    @Override
    public ReputationVO reputationByTarget(Long userId, String userType, String targetType, Long targetId) {
        if (!ROLE_STUDENT.equals(targetType) && !ROLE_EMPLOYER.equals(targetType)) {
            throw new BizException(ResultCode.BAD_REQUEST, "不支持的信誉对象类型: " + targetType);
        }
        if (!"ADMIN".equals(userType)) {
            Long ownId = ROLE_STUDENT.equals(userType) ? tryResolveStudent(userId) : tryResolveEmployer(userId);
            if (!targetType.equals(userType) || ownId == null || !ownId.equals(targetId)) {
                throw new BizException(ResultCode.FORBIDDEN, "仅可查看本人信誉明细", 403);
            }
        }
        return buildReputation(targetType, targetId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createArbitration(Long userId, ArbitrationCreateRequest request) {
        WorkReputationEvaluation evaluation = evaluationMapper.selectById(request.getEvaluationId());
        if (evaluation == null) {
            throw new BizException(ResultCode.NOT_FOUND, "评价不存在");
        }
        // 申请方需为被评价方
        Long studentId = tryResolveStudent(userId);
        Long employerId = tryResolveEmployer(userId);
        String applicantType;
        Long applicantId;
        if (ROLE_STUDENT.equals(evaluation.getEvaluatorType())
                && employerId != null && employerId.equals(evaluation.getTargetId())) {
            applicantType = ROLE_EMPLOYER;
            applicantId = employerId;
        } else if (ROLE_EMPLOYER.equals(evaluation.getEvaluatorType())
                && studentId != null && studentId.equals(evaluation.getTargetId())) {
            applicantType = ROLE_STUDENT;
            applicantId = studentId;
        } else {
            throw new BizException(ResultCode.FORBIDDEN, "只能对针对自身的评价发起仲裁", 403);
        }
        if (!EVAL_VALID.equals(evaluation.getStatus())) {
            throw new BizException(ResultCode.ILLEGAL_STATE, "仅有效评价可发起仲裁");
        }
        Long pending = arbitrationMapper.selectCount(Wrappers.<WorkArbitration>lambdaQuery()
                .eq(WorkArbitration::getEvaluationId, evaluation.getId())
                .eq(WorkArbitration::getStatus, ARB_PENDING));
        if (pending > 0) {
            throw new BizException(ResultCode.DATA_CONFLICT, "该评价已有进行中的仲裁");
        }
        // 条件更新评价状态，防止并发重复仲裁
        int changed = evaluationMapper.update(null, new LambdaUpdateWrapper<WorkReputationEvaluation>()
                .eq(WorkReputationEvaluation::getId, evaluation.getId())
                .eq(WorkReputationEvaluation::getStatus, EVAL_VALID)
                .set(WorkReputationEvaluation::getStatus, EVAL_UNDER_ARBITRATION));
        if (changed == 0) {
            throw new BizException(ResultCode.DATA_CONFLICT, "评价状态已变化，请刷新后重试");
        }
        WorkArbitration arbitration = new WorkArbitration();
        arbitration.setEvaluationId(evaluation.getId());
        arbitration.setApplicantType(applicantType);
        arbitration.setApplicantId(applicantId);
        arbitration.setReason(request.getReason());
        arbitration.setMaterialIds(request.getMaterialIds());
        arbitration.setStatus(ARB_PENDING);
        arbitrationMapper.insert(arbitration);
        if (messageService != null) {
            messageService.notifyAdmins("ARBITRATION", "新的信誉仲裁待审核", "有用户对评价发起了信誉仲裁，请及时审核。", arbitration.getId());
        }
        return arbitration.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void auditArbitration(Long userId, Long arbitrationId, ArbitrationAuditRequest request) {
        WorkArbitration arbitration = arbitrationMapper.selectById(arbitrationId);
        if (arbitration == null) {
            throw new BizException(ResultCode.NOT_FOUND, "仲裁申请不存在");
        }
        WorkReputationEvaluation evaluation = evaluationMapper.selectById(arbitration.getEvaluationId());
        if (evaluation == null) {
            throw new BizException(ResultCode.NOT_FOUND, "评价不存在");
        }
        if (!ARB_PENDING.equals(arbitration.getStatus())) {
            throw new BizException(ResultCode.ILLEGAL_STATE, "仲裁申请已处理");
        }
        boolean approved = Boolean.TRUE.equals(request.getApproved());
        int arbRows = arbitrationMapper.update(null, new LambdaUpdateWrapper<WorkArbitration>()
                .eq(WorkArbitration::getId, arbitration.getId())
                .eq(WorkArbitration::getStatus, ARB_PENDING)
                .set(WorkArbitration::getStatus, approved ? ARB_APPROVED : ARB_REJECTED)
                .set(WorkArbitration::getAdminRemark, request.getAdminRemark())
                .set(WorkArbitration::getAuditTime, LocalDateTime.now()));
        if (arbRows == 0) {
            throw new BizException(ResultCode.ILLEGAL_STATE, "仲裁申请已处理");
        }

        if (approved) {
            // 条件更新：只有仲裁中的评价才转为无效并冲销，避免重复回补
            int evalRows = evaluationMapper.update(null, new LambdaUpdateWrapper<WorkReputationEvaluation>()
                    .eq(WorkReputationEvaluation::getId, evaluation.getId())
                    .eq(WorkReputationEvaluation::getStatus, EVAL_UNDER_ARBITRATION)
                    .set(WorkReputationEvaluation::getStatus, EVAL_INVALID)
                    .set(WorkReputationEvaluation::getInvalidReason, "仲裁通过：" + request.getAdminRemark()));
            if (evalRows > 0) {
                String targetType = "EMPLOYER".equals(evaluation.getEvaluatorType()) ? ROLE_STUDENT : "EMPLOYER";
                BigDecimal original = appliedDeltaOf(targetType, evaluation.getTargetId(), evaluation.getId(), reputationDeltaOf(evaluation));
                // 回补评价影响（按首次实际生效分值冲销）
                applyScoreChange(targetType, evaluation.getTargetId(), original.negate(),
                        CHANGE_ARBITRATION_PASS, evaluation.getId(), "仲裁通过，撤销差异评分影响");
            }
        } else {
            evaluationMapper.update(null, new LambdaUpdateWrapper<WorkReputationEvaluation>()
                    .eq(WorkReputationEvaluation::getId, evaluation.getId())
                    .eq(WorkReputationEvaluation::getStatus, EVAL_UNDER_ARBITRATION)
                    .set(WorkReputationEvaluation::getStatus, EVAL_VALID));
        }
        if (messageService != null) {
            String title = "仲裁结果通知";
            String content = "你提交的信誉仲裁申请" + (approved ? "已通过，相关评价已撤销并修正信誉分。" : "已被驳回。");
            if (ROLE_STUDENT.equals(arbitration.getApplicantType())) {
                messageService.notifyStudent(arbitration.getApplicantId(), "ARBITRATION", title, content, arbitration.getId());
            } else {
                messageService.notifyEmployer(arbitration.getApplicantId(), "ARBITRATION", title, content, arbitration.getId());
            }
        }
    }

    // ================== 内部方法 ==================

    private ReputationVO buildReputation(String targetType, Long targetId) {
        WorkReputationScore last = scoreMapper.selectOne(
                Wrappers.<WorkReputationScore>lambdaQuery()
                        .eq(WorkReputationScore::getTargetType, targetType)
                        .eq(WorkReputationScore::getTargetId, targetId)
                        .orderByDesc(WorkReputationScore::getCreateTime)
                        .orderByDesc(WorkReputationScore::getId)
                        .last("LIMIT 1"));
        List<WorkReputationScore> records = scoreMapper.selectList(
                Wrappers.<WorkReputationScore>lambdaQuery()
                        .eq(WorkReputationScore::getTargetType, targetType)
                        .eq(WorkReputationScore::getTargetId, targetId)
                        .orderByDesc(WorkReputationScore::getCreateTime)
                        .orderByDesc(WorkReputationScore::getId));
        ReputationVO vo = new ReputationVO();
        vo.setTargetType(targetType);
        vo.setTargetId(targetId);
        vo.setTargetName(resolveTargetName(targetType, targetId));
        vo.setCurrentScore(last == null ? new BigDecimal("100.00") : last.getScore());
        vo.setRecords(records.stream().map(r -> {
            ReputationRecordVO rv = new ReputationRecordVO();
            rv.setId(r.getId());
            rv.setChangeType(r.getChangeType());
            rv.setChangeScore(r.getChangeScore());
            rv.setScore(r.getScore());
            rv.setReason(r.getReason());
            rv.setCreateTime(r.getCreateTime());
            return rv;
        }).toList());
        return vo;
    }

    private void applyScoreChange(String targetType, Long targetId, BigDecimal delta,
                                  String changeType, Long relateId, String reason) {
        BigDecimal current = currentScore(targetType, targetId);
        BigDecimal newScore = current.add(delta).max(BigDecimal.ZERO).min(new BigDecimal("100.00"));
        WorkReputationScore score = new WorkReputationScore();
        score.setTargetType(targetType);
        score.setTargetId(targetId);
        score.setScore(newScore);
        score.setChangeType(changeType);
        BigDecimal applied = newScore.subtract(current);
        score.setChangeScore(applied);
        score.setRelateId(relateId);
        score.setReason(reason);
        scoreMapper.insert(score);
        // 同步档案表
        if ("STUDENT".equals(targetType)) {
            StudentProfile p = studentProfileMapper.selectById(targetId);
            if (p != null) {
                StudentProfile u = new StudentProfile();
                u.setId(p.getId());
                u.setReputationScore(newScore);
                studentProfileMapper.updateById(u);
            }
        } else {
            EmployerProfile p = employerProfileMapper.selectById(targetId);
            if (p != null) {
                EmployerProfile u = new EmployerProfile();
                u.setId(p.getId());
                u.setReputationScore(newScore);
                u.setReputationLevel(reputationLevelOf(newScore));
                employerProfileMapper.updateById(u);
            }
        }
    }

    private BigDecimal appliedDeltaOf(String targetType, Long targetId, Long evaluationId, BigDecimal fallback) {
        WorkReputationScore record = scoreMapper.selectOne(Wrappers.<WorkReputationScore>lambdaQuery()
                .eq(WorkReputationScore::getTargetType, targetType)
                .eq(WorkReputationScore::getTargetId, targetId)
                .eq(WorkReputationScore::getChangeType, CHANGE_EVALUATION)
                .eq(WorkReputationScore::getRelateId, evaluationId)
                .orderByDesc(WorkReputationScore::getId)
                .last("LIMIT 1"));
        return record != null && record.getChangeScore() != null ? record.getChangeScore() : fallback;
    }

    private String reputationLevelOf(BigDecimal score) {
        if (score == null) {
            return "C";
        }
        if (score.compareTo(new BigDecimal("95")) >= 0) {
            return "S";
        }
        if (score.compareTo(new BigDecimal("85")) >= 0) {
            return "A";
        }
        if (score.compareTo(new BigDecimal("70")) >= 0) {
            return "B";
        }
        return "C";
    }
    private BigDecimal currentScore(String targetType, Long targetId) {
        WorkReputationScore last = scoreMapper.selectOne(
                Wrappers.<WorkReputationScore>lambdaQuery()
                        .eq(WorkReputationScore::getTargetType, targetType)
                        .eq(WorkReputationScore::getTargetId, targetId)
                        .orderByDesc(WorkReputationScore::getCreateTime)
                        .orderByDesc(WorkReputationScore::getId)
                        .last("LIMIT 1"));
        return last == null ? new BigDecimal("100.00") : last.getScore();
    }

    private BigDecimal reputationDeltaOf(WorkReputationEvaluation evaluation) {
        Integer avg;
        if (ROLE_STUDENT.equals(evaluation.getEvaluatorType())) {
            avg = avgOf(evaluation.getDimWorkArrange(), evaluation.getDimSalaryTimely(),
                    evaluation.getDimEnvironment(), evaluation.getDimCommunication());
        } else {
            avg = avgOf(evaluation.getDimAttitude(), evaluation.getDimAttendance(), evaluation.getDimQuality());
        }
        return reputationDelta(avg);
    }

    private BigDecimal reputationDelta(Integer avg) {
        if (avg == null) {
            return SCORE_ZERO;
        }
        if (avg >= 4) {
            return SCORE_GOOD;
        }
        if (avg == 3) {
            return SCORE_ZERO;
        }
        return SCORE_BAD;
    }

    private Integer avgOf(Integer... values) {
        int sum = 0;
        int count = 0;
        for (Integer v : values) {
            if (v != null) {
                sum += v;
                count++;
            }
        }
        return count == 0 ? null : (int) Math.round(sum / (double) count);
    }

    private String buildChangeReason(String evaluatorType, String suffix) {
        return ("STUDENT".equals(evaluatorType) ? "单位被学生评价" : "学生被单位评价") + "，信誉分变动（" + suffix + "）";
    }

    private List<EvaluationVO> toEvaluationVOList(List<WorkReputationEvaluation> evaluations) {
        if (evaluations.isEmpty()) {
            return List.of();
        }
        Set<Long> empIds = evaluations.stream().map(WorkReputationEvaluation::getEmploymentId).collect(Collectors.toSet());
        Map<Long, Employment> empMap = empIds.isEmpty() ? Map.of()
                : employmentMapper.selectBatchIds(empIds).stream().collect(Collectors.toMap(Employment::getId, e -> e));
        Set<Long> jobIds = empMap.values().stream().map(Employment::getJobId).collect(Collectors.toSet());
        Map<Long, JobPosition> jobMap = jobIds.isEmpty() ? Map.of()
                : jobPositionMapper.selectBatchIds(jobIds).stream().collect(Collectors.toMap(JobPosition::getId, j -> j));
        Map<Long, String> studentNames = studentsName(empMap.values().stream().map(Employment::getStudentId).collect(Collectors.toSet()));
        Map<Long, String> employerNames = employersName(empMap.values().stream().map(Employment::getEmployerId).collect(Collectors.toSet()));
        return evaluations.stream().map(e -> {
            EvaluationVO vo = new EvaluationVO();
            vo.setId(e.getId());
            vo.setEmploymentId(e.getEmploymentId());
            vo.setEvaluatorType(e.getEvaluatorType());
            vo.setEvaluatorId(e.getEvaluatorId());
            vo.setTargetId(e.getTargetId());
            vo.setEvaluatorName("STUDENT".equals(e.getEvaluatorType())
                    ? studentNames.get(e.getEvaluatorId()) : employerNames.get(e.getEvaluatorId()));
            vo.setTargetName("STUDENT".equals(e.getEvaluatorType())
                    ? employerNames.get(e.getTargetId()) : studentNames.get(e.getTargetId()));
            Employment emp = empMap.get(e.getEmploymentId());
            if (emp != null) {
                JobPosition job = jobMap.get(emp.getJobId());
                vo.setJobName(job != null ? job.getJobName() : null);
            }
            vo.setDimWorkArrange(e.getDimWorkArrange());
            vo.setDimSalaryTimely(e.getDimSalaryTimely());
            vo.setDimEnvironment(e.getDimEnvironment());
            vo.setDimCommunication(e.getDimCommunication());
            vo.setDimAttitude(e.getDimAttitude());
            vo.setDimAttendance(e.getDimAttendance());
            vo.setDimQuality(e.getDimQuality());
            vo.setAvgScore(avgOf(e.getDimWorkArrange(), e.getDimSalaryTimely(), e.getDimEnvironment(),
                    e.getDimCommunication(), e.getDimAttitude(), e.getDimAttendance(), e.getDimQuality()));
            vo.setContent(e.getContent());
            vo.setStatus(e.getStatus());
            vo.setInvalidReason(e.getInvalidReason());
            vo.setCreateTime(e.getCreateTime());
            return vo;
        }).toList();
    }

    private List<ArbitrationVO> toArbitrationVOList(List<WorkArbitration> arbitrations) {
        if (arbitrations.isEmpty()) {
            return List.of();
        }
        Set<Long> evalIds = arbitrations.stream().map(WorkArbitration::getEvaluationId).collect(Collectors.toSet());
        Map<Long, WorkReputationEvaluation> evalMap = evalIds.isEmpty() ? Map.of()
                : evaluationMapper.selectBatchIds(evalIds).stream().collect(Collectors.toMap(WorkReputationEvaluation::getId, e -> e));
        Set<Long> evalEmpIds = evalMap.values().stream().map(WorkReputationEvaluation::getEmploymentId).collect(Collectors.toSet());
        Map<Long, Employment> empMap = evalEmpIds.isEmpty() ? Map.of()
                : employmentMapper.selectBatchIds(evalEmpIds).stream().collect(Collectors.toMap(Employment::getId, e -> e));
        Set<Long> jobIds = empMap.values().stream().map(Employment::getJobId).collect(Collectors.toSet());
        Map<Long, JobPosition> jobMap = jobIds.isEmpty() ? Map.of()
                : jobPositionMapper.selectBatchIds(jobIds).stream().collect(Collectors.toMap(JobPosition::getId, j -> j));
        Map<Long, String> studentNames = studentsName(empMap.values().stream().map(Employment::getStudentId).collect(Collectors.toSet()));
        Map<Long, String> employerNames = employersName(empMap.values().stream().map(Employment::getEmployerId).collect(Collectors.toSet()));
        return arbitrations.stream().map(a -> {
            ArbitrationVO vo = new ArbitrationVO();
            vo.setId(a.getId());
            vo.setEvaluationId(a.getEvaluationId());
            vo.setApplicantType(a.getApplicantType());
            vo.setApplicantId(a.getApplicantId());
            vo.setApplicantName("STUDENT".equals(a.getApplicantType())
                    ? studentNames.get(a.getApplicantId()) : employerNames.get(a.getApplicantId()));
            vo.setReason(a.getReason());
            vo.setMaterialIds(a.getMaterialIds());
            vo.setStatus(a.getStatus());
            vo.setAdminRemark(a.getAdminRemark());
            vo.setAuditTime(a.getAuditTime());
            vo.setCreateTime(a.getCreateTime());
            WorkReputationEvaluation eval = evalMap.get(a.getEvaluationId());
            if (eval != null) {
                vo.setTargetName("STUDENT".equals(a.getApplicantType())
                        ? employerNames.get(eval.getTargetId()) : studentNames.get(eval.getTargetId()));
                Employment emp = empMap.get(eval.getEmploymentId());
                if (emp != null) {
                    JobPosition job = jobMap.get(emp.getJobId());
                    vo.setJobName(job != null ? job.getJobName() : null);
                }
            }
            return vo;
        }).toList();
    }

    private Map<Long, String> studentsName(Set<Long> ids) {
        if (ids.isEmpty()) {
            return Map.of();
        }
        return studentProfileMapper.selectBatchIds(ids).stream()
                .collect(Collectors.toMap(StudentProfile::getId, StudentProfile::getName, (a, b) -> a));
    }

    private Map<Long, String> employersName(Set<Long> ids) {
        if (ids.isEmpty()) {
            return Map.of();
        }
        return employerProfileMapper.selectBatchIds(ids).stream()
                .collect(Collectors.toMap(EmployerProfile::getId, EmployerProfile::getUnitName, (a, b) -> a));
    }

    private String resolveTargetName(String targetType, Long targetId) {
        if ("STUDENT".equals(targetType)) {
            StudentProfile p = studentProfileMapper.selectById(targetId);
            return p != null ? p.getName() : null;
        }
        EmployerProfile p = employerProfileMapper.selectById(targetId);
        return p != null ? p.getUnitName() : null;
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