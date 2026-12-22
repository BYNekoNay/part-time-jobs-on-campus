package com.campus.workstudy.modules.attendance.service.impl;

import com.campus.workstudy.common.util.PageUtil;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.workstudy.common.exception.BizException;
import com.campus.workstudy.common.result.ResultCode;
import com.campus.workstudy.modules.application.entity.Employment;
import com.campus.workstudy.modules.application.mapper.EmploymentMapper;
import com.campus.workstudy.modules.attendance.dto.LeaveAuditRequest;
import com.campus.workstudy.modules.attendance.dto.LeaveCreateRequest;
import com.campus.workstudy.modules.attendance.entity.WorkAttendance;
import com.campus.workstudy.modules.attendance.entity.WorkLeaveRequest;
import com.campus.workstudy.modules.attendance.entity.WorkWorkhour;
import com.campus.workstudy.modules.attendance.mapper.WorkAttendanceMapper;
import com.campus.workstudy.modules.attendance.mapper.WorkLeaveRequestMapper;
import com.campus.workstudy.modules.attendance.mapper.WorkWorkhourMapper;
import com.campus.workstudy.modules.attendance.service.LeaveService;
import com.campus.workstudy.modules.attendance.vo.LeaveVO;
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

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class LeaveServiceImpl implements LeaveService {

    private static final String ROLE_EMPLOYER = "EMPLOYER";
    private static final String ROLE_STUDENT = "STUDENT";
    private static final String STATUS_ACTIVE = "ACTIVE";
    private static final Set<String> LEAVE_TYPES = Set.of("SICK", "PERSONAL", "OTHER");
    private static final String LEAVE_APPROVED = "LEAVE_APPROVED";

    private final WorkLeaveRequestMapper leaveMapper;
    private final WorkWorkhourMapper workhourMapper;
    private final WorkAttendanceMapper attendanceMapper;
    private final EmploymentMapper employmentMapper;
    private final JobPositionMapper jobPositionMapper;
    private final StudentProfileMapper studentProfileMapper;
    private final EmployerProfileMapper employerProfileMapper;
    private final MessageService messageService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(Long userId, LeaveCreateRequest request) {
        Long studentId = resolveStudentId(userId);
        if (!LEAVE_TYPES.contains(request.getLeaveType())) {
            throw new BizException(ResultCode.BAD_REQUEST, "不支持的请假类型: " + request.getLeaveType());
        }
        if (!request.getEndTime().isAfter(request.getStartTime())) {
            throw new BizException(ResultCode.BAD_REQUEST, "请假结束时间必须晚于开始时间");
        }
        if (request.getStartTime().isBefore(LocalDateTime.now())) {
            throw new BizException(ResultCode.BAD_REQUEST, "请假开始时间不能早于当前时间");
        }
        if (java.time.temporal.ChronoUnit.DAYS.between(request.getStartTime().toLocalDate(),
                request.getEndTime().toLocalDate()) > 366) {
            throw new BizException(ResultCode.BAD_REQUEST, "请假天数超过上限");
        }
        Long overlap = leaveMapper.selectCount(Wrappers.<WorkLeaveRequest>lambdaQuery()
                .eq(WorkLeaveRequest::getEmploymentId, request.getEmploymentId())
                .in(WorkLeaveRequest::getStatus, "PENDING_REVIEW", "APPROVED")
                .le(WorkLeaveRequest::getStartTime, request.getEndTime())
                .ge(WorkLeaveRequest::getEndTime, request.getStartTime()));
        if (overlap > 0) {
            throw new BizException(ResultCode.DATA_CONFLICT, "该时间段已有待审批或已批准的请假");
        }
        Employment employment = employmentMapper.selectById(request.getEmploymentId());
        if (employment == null || !employment.getStudentId().equals(studentId)) {
            throw new BizException(ResultCode.FORBIDDEN, "无权为他人雇佣记录请假", 403);
        }
        if (!STATUS_ACTIVE.equals(employment.getStatus())) {
            throw new BizException(ResultCode.ILLEGAL_STATE, "当前雇佣关系非生效状态，不可请假");
        }
        WorkLeaveRequest leave = new WorkLeaveRequest();
        leave.setEmploymentId(employment.getId());
        leave.setStudentId(studentId);
        leave.setLeaveType(request.getLeaveType());
        leave.setReason(request.getReason());
        leave.setStartTime(request.getStartTime());
        leave.setEndTime(request.getEndTime());
        leave.setStatus("PENDING_REVIEW");
        leaveMapper.insert(leave);
        messageService.notifyEmployer(employment.getEmployerId(), "LEAVE", "收到请假申请",
                "有学生提交了请假申请，请及时审批。", leave.getId());
        return leave.getId();
    }

    @Override
    public Page<LeaveVO> page(Long userId, String userType, String status, Long page, Long size) {
        var wrapper = Wrappers.<WorkLeaveRequest>lambdaQuery();
        if (ROLE_STUDENT.equals(userType)) {
            wrapper.eq(WorkLeaveRequest::getStudentId, resolveStudentId(userId));
        } else if (ROLE_EMPLOYER.equals(userType)) {
            Set<Long> empIds = employmentIdsOfEmployer(resolveEmployerId(userId));
            if (empIds.isEmpty()) {
                empIds = Set.of(-1L);
            }
            wrapper.in(WorkLeaveRequest::getEmploymentId, empIds);
        }
        wrapper.eq(org.springframework.util.StringUtils.hasText(status), WorkLeaveRequest::getStatus, status)
                .orderByDesc(WorkLeaveRequest::getId);
        Page<WorkLeaveRequest> paged = leaveMapper.selectPage(PageUtil.of(page, size), wrapper);
        List<LeaveVO> records = toVOList(paged.getRecords());
        Page<LeaveVO> voPage = new Page<>(paged.getCurrent(), paged.getSize(), paged.getTotal());
        voPage.setRecords(records);
        return voPage;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void audit(Long userId, LeaveAuditRequest request) {
        WorkLeaveRequest leave = leaveMapper.selectById(request.getLeaveId());
        if (leave == null) {
            throw new BizException(ResultCode.NOT_FOUND, "请假记录不存在");
        }
        Long employerId = resolveEmployerId(userId);
        Employment employment = employmentMapper.selectById(leave.getEmploymentId());
        if (employment == null || !employment.getEmployerId().equals(employerId)) {
            throw new BizException(ResultCode.FORBIDDEN, "无权审核他人单位的请假", 403);
        }
        if (!"PENDING_REVIEW".equals(leave.getStatus())) {
            throw new BizException(ResultCode.ILLEGAL_STATE, "仅待审核的请假可被处理");
        }
        boolean approved = Boolean.TRUE.equals(request.getApproved());
        if (approved) {
            ensureLeaveApprovable(leave);
        }
        int rows = leaveMapper.update(null, new LambdaUpdateWrapper<WorkLeaveRequest>()
                .eq(WorkLeaveRequest::getId, leave.getId())
                .eq(WorkLeaveRequest::getStatus, "PENDING_REVIEW")
                .set(WorkLeaveRequest::getStatus, approved ? "APPROVED" : "REJECTED")
                .set(WorkLeaveRequest::getAuditTime, LocalDateTime.now()));
        if (rows == 0) {
            throw new BizException(ResultCode.ILLEGAL_STATE, "请假状态已变化，请刷新后重试");
        }
        if (approved) {
            markLeaveDays(leave);
        }
        messageService.notifyStudent(leave.getStudentId(), "LEAVE", "请假申请已处理",
                approved ? "你的请假申请已批准。" : "你的请假申请被驳回。", leave.getId());
    }

    private void ensureLeaveApprovable(WorkLeaveRequest leave) {
        LocalDate start = leave.getStartTime().toLocalDate();
        LocalDate end = leave.getEndTime().toLocalDate();
        for (LocalDate d = start; !d.isAfter(end); d = d.plusDays(1)) {
            Long checkedIn = attendanceMapper.selectCount(Wrappers.<WorkAttendance>lambdaQuery()
                    .eq(WorkAttendance::getEmploymentId, leave.getEmploymentId())
                    .eq(WorkAttendance::getWorkDate, d)
                    .isNotNull(WorkAttendance::getCheckInTime));
            if (checkedIn != null && checkedIn > 0) {
                throw new BizException(ResultCode.ILLEGAL_STATE, "请假日 " + d + " 已有签到记录，无法批准，请先修正考勤或驳回申请");
            }
            Long confirmed = workhourMapper.selectCount(Wrappers.<WorkWorkhour>lambdaQuery()
                    .eq(WorkWorkhour::getEmploymentId, leave.getEmploymentId())
                    .eq(WorkWorkhour::getStatPeriod, "DAY")
                    .eq(WorkWorkhour::getPeriodStart, d)
                    .eq(WorkWorkhour::getConfirmStatus, "CONFIRMED"));
            if (confirmed != null && confirmed > 0) {
                throw new BizException(ResultCode.ILLEGAL_STATE, "请假日 " + d + " 的工时已确认，无法批准");
            }
        }
    }
    private void markLeaveDays(WorkLeaveRequest leave) {
        LocalDate start = leave.getStartTime().toLocalDate();
        LocalDate end = leave.getEndTime().toLocalDate();
        long days = java.time.temporal.ChronoUnit.DAYS.between(start, end);
        if (days > 366) {
            throw new BizException(ResultCode.BAD_REQUEST, "请假天数超过上限");
        }
        for (LocalDate d = start; !d.isAfter(end); d = d.plusDays(1)) {
            WorkAttendance existing = attendanceMapper.selectOne(Wrappers.<WorkAttendance>lambdaQuery()
                    .eq(WorkAttendance::getEmploymentId, leave.getEmploymentId())
                    .eq(WorkAttendance::getWorkDate, d)
                    .last("LIMIT 1"));
            if (existing != null) {
                if (existing.getCheckInTime() == null) {
                    WorkAttendance a = new WorkAttendance();
                    a.setId(existing.getId());
                    a.setStatus(LEAVE_APPROVED);
                    attendanceMapper.updateById(a);
                }
            } else {
                WorkAttendance attendance = new WorkAttendance();
                attendance.setEmploymentId(leave.getEmploymentId());
                attendance.setStudentId(leave.getStudentId());
                attendance.setWorkDate(d);
                attendance.setStatus(LEAVE_APPROVED);
                try {
                    attendanceMapper.insert(attendance);
                } catch (org.springframework.dao.DuplicateKeyException ignored) {
                    // 并发已存在则跳过
                }
            }
            // 联动当日工时：待确认的日工时清零，避免请假日仍计薪
            workhourMapper.update(null, new LambdaUpdateWrapper<WorkWorkhour>()
                    .eq(WorkWorkhour::getEmploymentId, leave.getEmploymentId())
                    .eq(WorkWorkhour::getStatPeriod, "DAY")
                    .eq(WorkWorkhour::getPeriodStart, d)
                    .eq(WorkWorkhour::getConfirmStatus, "PENDING")
                    .set(WorkWorkhour::getWorkHours, java.math.BigDecimal.ZERO));
        }
    }

    // ===================== 内部方法 =====================

    private List<LeaveVO> toVOList(List<WorkLeaveRequest> leaves) {
        if (leaves.isEmpty()) {
            return List.of();
        }
        Set<Long> empIds = leaves.stream().map(WorkLeaveRequest::getEmploymentId).collect(Collectors.toSet());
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
        Set<Long> studentIds = leaves.stream().map(WorkLeaveRequest::getStudentId).collect(Collectors.toSet());
        Map<Long, String> studentNames = studentIds.isEmpty() ? Map.of()
                : studentProfileMapper.selectBatchIds(studentIds).stream()
                        .collect(Collectors.toMap(StudentProfile::getId, StudentProfile::getName, (a, b) -> a));
        return leaves.stream().map(l -> {
            LeaveVO vo = new LeaveVO();
            vo.setId(l.getId());
            vo.setEmploymentId(l.getEmploymentId());
            vo.setStudentId(l.getStudentId());
            vo.setStudentName(studentNames.get(l.getStudentId()));
            vo.setLeaveType(l.getLeaveType());
            vo.setReason(l.getReason());
            vo.setStartTime(l.getStartTime());
            vo.setEndTime(l.getEndTime());
            vo.setStatus(l.getStatus());
            vo.setAuditTime(l.getAuditTime());
            vo.setCreateTime(l.getCreateTime());
            Employment employment = empMap.get(l.getEmploymentId());
            if (employment != null) {
                vo.setUnitName(unitNames.get(employment.getEmployerId()));
                JobPosition job = jobMap.get(employment.getJobId());
                if (job != null) {
                    vo.setJobName(job.getJobName());
                }
            }
            return vo;
        }).toList();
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