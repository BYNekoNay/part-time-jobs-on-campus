package com.campus.workstudy.modules.attendance.service.impl;

import com.campus.workstudy.common.util.PageUtil;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.workstudy.common.exception.BizException;
import com.campus.workstudy.common.result.ResultCode;
import com.campus.workstudy.modules.application.entity.Employment;
import com.campus.workstudy.modules.application.mapper.EmploymentMapper;
import com.campus.workstudy.modules.attendance.dto.AttendanceCorrectRequest;
import com.campus.workstudy.modules.attendance.dto.AttendanceManualRequest;
import com.campus.workstudy.modules.attendance.dto.CheckInRequest;
import com.campus.workstudy.modules.attendance.dto.CheckOutRequest;
import com.campus.workstudy.modules.attendance.entity.WorkAttendance;
import com.campus.workstudy.modules.attendance.entity.WorkLeaveRequest;
import com.campus.workstudy.modules.attendance.entity.WorkWorkhour;
import com.campus.workstudy.modules.attendance.mapper.WorkAttendanceMapper;
import com.campus.workstudy.modules.attendance.mapper.WorkLeaveRequestMapper;
import com.campus.workstudy.modules.attendance.mapper.WorkWorkhourMapper;
import com.campus.workstudy.modules.attendance.service.AttendanceService;
import com.campus.workstudy.modules.attendance.vo.AttendanceVO;
import com.campus.workstudy.modules.attendance.vo.TodayAttendanceVO;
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

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AttendanceServiceImpl implements AttendanceService {

    private static final String ROLE_EMPLOYER = "EMPLOYER";
    private static final String ROLE_STUDENT = "STUDENT";
    private static final String STATUS_ACTIVE = "ACTIVE";
    private static final String STATUS_NORMAL = "NORMAL";
    private static final String STATUS_PENDING = "PENDING";
    private static final String PERIOD_DAY = "DAY";
    private static final Set<String> CORRECTABLE = Set.of("NORMAL", "LATE", "EARLY_LEAVE", "ABSENT", "LEAVE_APPROVED");

    private final WorkAttendanceMapper attendanceMapper;
    private final WorkLeaveRequestMapper leaveRequestMapper;
    private final WorkWorkhourMapper workhourMapper;
    private final EmploymentMapper employmentMapper;
    private final JobPositionMapper jobPositionMapper;
    private final StudentProfileMapper studentProfileMapper;
    private final EmployerProfileMapper employerProfileMapper;
    private final MessageService messageService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long checkIn(Long userId, CheckInRequest request) {
        Long studentId = resolveStudentId(userId);
        Employment employment = requireActiveEmployment(request.getEmploymentId());
        requireStudentOfEmployment(studentId, employment);
        LocalDate today = LocalDate.now();

        // 当日已批准请假则不可签到
        Long onLeave = leaveRequestMapper.selectCount(Wrappers.<WorkLeaveRequest>lambdaQuery()
                .eq(WorkLeaveRequest::getEmploymentId, employment.getId())
                .eq(WorkLeaveRequest::getStatus, "APPROVED")
                .le(WorkLeaveRequest::getStartTime, today.atTime(23, 59, 59))
                .ge(WorkLeaveRequest::getEndTime, today.atStartOfDay()));
        if (onLeave != null && onLeave > 0) {
            throw new BizException(ResultCode.ILLEGAL_STATE, "今日已批准请假，无需签到");
        }
        // 同一学生其他岗位存在未签退记录时禁止再签到
        Long unclosed = attendanceMapper.selectCount(Wrappers.<WorkAttendance>lambdaQuery()
                .eq(WorkAttendance::getStudentId, studentId)
                .ne(WorkAttendance::getEmploymentId, employment.getId())
                .isNotNull(WorkAttendance::getCheckInTime)
                .isNull(WorkAttendance::getCheckOutTime));
        if (unclosed != null && unclosed > 0) {
            throw new BizException(ResultCode.ILLEGAL_STATE, "存在其他岗位未签退的考勤记录，请先签退");
        }

        WorkAttendance existing = attendanceMapper.selectOne(Wrappers.<WorkAttendance>lambdaQuery()
                .eq(WorkAttendance::getEmploymentId, employment.getId())
                .eq(WorkAttendance::getWorkDate, today)
                .last("LIMIT 1"));
        if (existing != null && existing.getCheckInTime() != null) {
            throw new BizException(ResultCode.DATA_CONFLICT, "今日已签到");
        }
        if (existing != null) {
            existing.setCheckInTime(LocalDateTime.now());
            if (existing.getStatus() == null || !CORRECTABLE.contains(existing.getStatus())) {
                existing.setStatus(autoStatus(jobPositionMapper.selectById(employment.getJobId()), LocalDateTime.now(), null));
            }
            attendanceMapper.updateById(existing);
            return existing.getId();
        }
        WorkAttendance attendance = new WorkAttendance();
        attendance.setEmploymentId(employment.getId());
        attendance.setStudentId(studentId);
        attendance.setWorkDate(today);
        LocalDateTime nowIn = LocalDateTime.now();
        attendance.setCheckInTime(nowIn);
        JobPosition job = jobPositionMapper.selectById(employment.getJobId());
        attendance.setStatus(autoStatus(job, nowIn, null));
        attendanceMapper.insert(attendance);
        return attendance.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void checkOut(Long userId, CheckOutRequest request) {
        Long studentId = resolveStudentId(userId);
        WorkAttendance attendance = requireAttendance(request.getAttendanceId());
        if (!attendance.getStudentId().equals(studentId)) {
            throw new BizException(ResultCode.FORBIDDEN, "无权操作", 403);
        }
        if (attendance.getCheckInTime() == null) {
            throw new BizException(ResultCode.ILLEGAL_STATE, "请先签到再签退");
        }
        if (attendance.getCheckOutTime() != null) {
            throw new BizException(ResultCode.DATA_CONFLICT, "今日已签退");
        }
        LocalDateTime now = LocalDateTime.now();
        if (!now.isAfter(attendance.getCheckInTime())) {
            throw new BizException(ResultCode.BAD_REQUEST, "签退时间必须晚于签到时间");
        }
        // 条件更新，防止并发重复签退
        String newStatus = attendance.getStatus();
        if (STATUS_NORMAL.equals(newStatus) || STATUS_PENDING.equals(newStatus)) {
            Employment emp = employmentMapper.selectById(attendance.getEmploymentId());
            JobPosition job = emp == null ? null : jobPositionMapper.selectById(emp.getJobId());
            newStatus = autoStatus(job, attendance.getCheckInTime(), now);
        }
        int rows = attendanceMapper.update(null, new LambdaUpdateWrapper<WorkAttendance>()
                .eq(WorkAttendance::getId, attendance.getId())
                .isNull(WorkAttendance::getCheckOutTime)
                .set(WorkAttendance::getCheckOutTime, now)
                .set(WorkAttendance::getStatus, newStatus));
        if (rows == 0) {
            throw new BizException(ResultCode.DATA_CONFLICT, "今日已签退");
        }
        attendance.setCheckOutTime(now);
        upsertDayWorkhour(studentId, attendance);
    }

    private void upsertDayWorkhour(Long studentId, WorkAttendance attendance) {
        BigDecimal hours = computeHours(attendance.getCheckInTime(), attendance.getCheckOutTime());
        WorkWorkhour day = workhourMapper.selectOne(Wrappers.<WorkWorkhour>lambdaQuery()
                .eq(WorkWorkhour::getEmploymentId, attendance.getEmploymentId())
                .eq(WorkWorkhour::getStatPeriod, PERIOD_DAY)
                .eq(WorkWorkhour::getPeriodStart, attendance.getWorkDate())
                .last("LIMIT 1"));
        if (day != null) {
            // 已确认或申诉中的工时不允许被签退覆盖，避免破坏已结算数据
            if ("CONFIRMED".equals(day.getConfirmStatus()) || "DISPUTING".equals(day.getConfirmStatus())) {
                return;
            }
            day.setWorkHours(hours);
            day.setConfirmStatus(STATUS_PENDING);
            workhourMapper.updateById(day);
            return;
        }
        WorkWorkhour wh = new WorkWorkhour();
        wh.setEmploymentId(attendance.getEmploymentId());
        wh.setStudentId(studentId);
        wh.setStatPeriod(PERIOD_DAY);
        wh.setPeriodStart(attendance.getWorkDate());
        wh.setPeriodEnd(attendance.getWorkDate());
        wh.setWorkHours(hours);
        wh.setConfirmStatus(STATUS_PENDING);
        workhourMapper.insert(wh);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long manual(Long userId, AttendanceManualRequest request) {
        Long employerId = resolveEmployerId(userId);
        Employment employment = requireActiveEmployment(request.getEmploymentId());
        if (!employerId.equals(employment.getEmployerId())) {
            throw new BizException(ResultCode.FORBIDDEN, "无权操作该雇佣记录", 403);
        }
        LocalDate workDate = request.getWorkDate() != null ? request.getWorkDate() : request.getCheckInTime().toLocalDate();
        if (request.getCheckOutTime() != null && !request.getCheckOutTime().isAfter(request.getCheckInTime())) {
            throw new BizException(ResultCode.BAD_REQUEST, "签退时间必须晚于签到时间");
        }
        WorkAttendance existing = attendanceMapper.selectOne(Wrappers.<WorkAttendance>lambdaQuery()
                .eq(WorkAttendance::getEmploymentId, employment.getId())
                .eq(WorkAttendance::getWorkDate, workDate)
                .last("LIMIT 1"));
        if (existing != null) {
            throw new BizException(ResultCode.DATA_CONFLICT, "该日期已有考勤记录，请使用修正功能");
        }
        JobPosition job = jobPositionMapper.selectById(employment.getJobId());
        String status = StringUtils.hasText(request.getStatus())
                ? request.getStatus() : autoStatus(job, request.getCheckInTime(), request.getCheckOutTime());
        if (!CORRECTABLE.contains(status)) {
            throw new BizException(ResultCode.BAD_REQUEST, "考勤状态不合法");
        }
        WorkAttendance att = new WorkAttendance();
        att.setEmploymentId(employment.getId());
        att.setStudentId(employment.getStudentId());
        att.setWorkDate(workDate);
        att.setCheckInTime(request.getCheckInTime());
        att.setCheckOutTime(request.getCheckOutTime());
        att.setStatus(status);
        att.setUnitRemark(request.getUnitRemark());
        att.setCorrectedBy(employerId);
        att.setCorrectedTime(LocalDateTime.now());
        attendanceMapper.insert(att);
        if (att.getCheckOutTime() != null) {
            upsertDayWorkhour(employment.getStudentId(), att);
        }
        return att.getId();
    }

    private String autoStatus(JobPosition job, LocalDateTime checkIn, LocalDateTime checkOut) {
        if (job == null || !StringUtils.hasText(job.getWorkTimeDesc())) {
            return STATUS_NORMAL;
        }
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("(\\d{1,2})[:：](\\d{2})").matcher(job.getWorkTimeDesc());
        java.util.List<String> times = new java.util.ArrayList<>();
        while (m.find()) {
            times.add(m.group(1) + ":" + m.group(2));
        }
        if (times.isEmpty()) {
            return STATUS_NORMAL;
        }
        LocalDate date = checkIn.toLocalDate();
        if (times.size() >= 2) {
            String[] start = times.get(0).split(":");
            LocalDateTime expectStart = date.atTime(Integer.parseInt(start[0]), Integer.parseInt(start[1]));
            if (checkIn.isAfter(expectStart.plusMinutes(1))) {
                return "LATE";
            }
            if (checkOut != null) {
                String[] end = times.get(times.size() - 1).split(":");
                LocalDateTime expectEnd = date.atTime(Integer.parseInt(end[0]), Integer.parseInt(end[1]));
                if (expectEnd.isBefore(expectStart)) {
                    expectEnd = expectEnd.plusDays(1);
                }
                if (checkOut.isBefore(expectEnd)) {
                    return "EARLY_LEAVE";
                }
            }
        }
        return STATUS_NORMAL;
    }
    @Override
    public Page<AttendanceVO> page(Long userId, String userType, Long employmentId, String status,
                                   LocalDate startDate, LocalDate endDate, Long page, Long size) {
        var wrapper = Wrappers.<WorkAttendance>lambdaQuery();
        if (ROLE_STUDENT.equals(userType)) {
            wrapper.eq(WorkAttendance::getStudentId, resolveStudentId(userId));
        } else if (ROLE_EMPLOYER.equals(userType)) {
            Set<Long> empIds = employmentIdsOfEmployer(resolveEmployerId(userId));
            if (empIds.isEmpty()) {
                empIds = Set.of(-1L);
            }
            wrapper.in(WorkAttendance::getEmploymentId, empIds);
        }
        wrapper.eq(employmentId != null, WorkAttendance::getEmploymentId, employmentId)
                .eq(StringUtils.hasText(status), WorkAttendance::getStatus, status)
                .ge(startDate != null, WorkAttendance::getWorkDate, startDate)
                .le(endDate != null, WorkAttendance::getWorkDate, endDate)
                .orderByDesc(WorkAttendance::getWorkDate)
                .orderByDesc(WorkAttendance::getId);

        Page<WorkAttendance> paged = attendanceMapper.selectPage(PageUtil.of(page, size), wrapper);
        List<AttendanceVO> records = toVOList(paged.getRecords());
        Page<AttendanceVO> voPage = new Page<>(paged.getCurrent(), paged.getSize(), paged.getTotal());
        voPage.setRecords(records);
        return voPage;
    }

    @Override
    public List<TodayAttendanceVO> today(Long userId) {
        Long studentId = resolveStudentId(userId);
        List<Employment> employments = employmentMapper.selectList(Wrappers.<Employment>lambdaQuery()
                .eq(Employment::getStudentId, studentId)
                .eq(Employment::getStatus, STATUS_ACTIVE));
        if (employments.isEmpty()) {
            return List.of();
        }
        LocalDate today = LocalDate.now();
        Set<Long> empIds = employments.stream().map(Employment::getId).collect(Collectors.toSet());
        List<WorkAttendance> todayAtt = attendanceMapper.selectList(Wrappers.<WorkAttendance>lambdaQuery()
                .in(WorkAttendance::getEmploymentId, empIds)
                .eq(WorkAttendance::getWorkDate, today));
        Map<Long, WorkAttendance> attMap = todayAtt.stream()
                .collect(Collectors.toMap(WorkAttendance::getEmploymentId, a -> a));
        Set<Long> jobIds = employments.stream().map(Employment::getJobId).collect(Collectors.toSet());
        Map<Long, JobPosition> jobMap = jobPositionMapper.selectBatchIds(jobIds).stream()
                .collect(Collectors.toMap(JobPosition::getId, j -> j));
        Set<Long> employerIds = employments.stream().map(Employment::getEmployerId).collect(Collectors.toSet());
        Map<Long, String> unitNames = employerProfileMapper.selectBatchIds(employerIds).stream()
                .collect(Collectors.toMap(EmployerProfile::getId, EmployerProfile::getUnitName, (a, b) -> a));

        List<TodayAttendanceVO> result = new java.util.ArrayList<>();
        for (Employment employment : employments) {
            TodayAttendanceVO vo = new TodayAttendanceVO();
            vo.setEmploymentId(employment.getId());
            vo.setSalaryStandard(employment.getSalaryStandard());
            JobPosition job = jobMap.get(employment.getJobId());
            if (job != null) {
                vo.setJobName(job.getJobName());
                vo.setUnitName(unitNames.get(employment.getEmployerId()));
            }
            WorkAttendance att = attMap.get(employment.getId());
            if (att != null) {
                vo.setAttendanceId(att.getId());
                vo.setCheckInTime(att.getCheckInTime());
                vo.setCheckOutTime(att.getCheckOutTime());
                vo.setStatus(att.getStatus());
            }
            result.add(vo);
        }
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void correct(Long userId, Long attendanceId, AttendanceCorrectRequest request) {
        WorkAttendance attendance = requireAttendance(attendanceId);
        Long employerId = resolveEmployerId(userId);
        Employment employment = employmentMapper.selectById(attendance.getEmploymentId());
        if (employment == null || !employment.getEmployerId().equals(employerId)) {
            throw new BizException(ResultCode.FORBIDDEN, "无权修正其他单位的考勤", 403);
        }
        if (!CORRECTABLE.contains(request.getStatus())) {
            throw new BizException(ResultCode.BAD_REQUEST, "不支持的考勤状态: " + request.getStatus());
        }
        attendance.setStatus(request.getStatus());
        attendance.setUnitRemark(request.getUnitRemark());
        attendance.setCorrectedBy(userId);
        attendance.setCorrectedTime(LocalDateTime.now());
        attendanceMapper.updateById(attendance);
        // 联动当日工时：仅对待确认状态的日工时同步，已确认/申诉中不覆盖
        WorkWorkhour day = workhourMapper.selectOne(Wrappers.<WorkWorkhour>lambdaQuery()
                .eq(WorkWorkhour::getEmploymentId, attendance.getEmploymentId())
                .eq(WorkWorkhour::getStatPeriod, PERIOD_DAY)
                .eq(WorkWorkhour::getPeriodStart, attendance.getWorkDate())
                .last("LIMIT 1"));
        if (day != null && STATUS_PENDING.equals(day.getConfirmStatus())) {
            BigDecimal hours = ("ABSENT".equals(request.getStatus()) || "LEAVE_APPROVED".equals(request.getStatus()))
                    ? BigDecimal.ZERO
                    : computeHours(attendance.getCheckInTime(), attendance.getCheckOutTime());
            workhourMapper.update(null, new LambdaUpdateWrapper<WorkWorkhour>()
                    .eq(WorkWorkhour::getId, day.getId())
                    .eq(WorkWorkhour::getConfirmStatus, STATUS_PENDING)
                    .set(WorkWorkhour::getWorkHours, hours));
        }
        messageService.notifyStudent(attendance.getStudentId(), "ATTENDANCE", "考勤记录已修正",
                "你 " + attendance.getWorkDate() + " 的考勤状态已被单位修正为 " + request.getStatus()
                        + (StringUtils.hasText(request.getUnitRemark()) ? "（" + request.getUnitRemark() + "）" : ""),
                attendance.getId());
    }

    // ===================== 内部方法 =====================

    private BigDecimal computeHours(LocalDateTime from, LocalDateTime to) {
        if (from == null || to == null) {
            return BigDecimal.ZERO;
        }
        if (!to.isAfter(from)) {
            return BigDecimal.ZERO;
        }
        BigDecimal seconds = BigDecimal.valueOf(Duration.between(from, to).getSeconds());
        BigDecimal hours = seconds.divide(BigDecimal.valueOf(3600), 6, RoundingMode.HALF_UP);
        // 单日工时上限 24 小时，防止跨夜未签退刷高工时
        if (hours.compareTo(new BigDecimal("24")) > 0) {
            hours = new BigDecimal("24");
        }
        return hours.setScale(2, RoundingMode.HALF_UP);
    }

    private List<AttendanceVO> toVOList(List<WorkAttendance> attendances) {
        if (attendances.isEmpty()) {
            return List.of();
        }
        Set<Long> empIds = attendances.stream().map(WorkAttendance::getEmploymentId).collect(Collectors.toSet());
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
        Set<Long> studentIds = attendances.stream().map(WorkAttendance::getStudentId).collect(Collectors.toSet());
        Map<Long, String> studentNames = studentIds.isEmpty() ? Map.of()
                : studentProfileMapper.selectBatchIds(studentIds).stream()
                        .collect(Collectors.toMap(StudentProfile::getId, StudentProfile::getName, (a, b) -> a));
        return attendances.stream().map(a -> {
            AttendanceVO vo = new AttendanceVO();
            vo.setId(a.getId());
            vo.setEmploymentId(a.getEmploymentId());
            vo.setStudentId(a.getStudentId());
            vo.setStudentName(studentNames.get(a.getStudentId()));
            vo.setWorkDate(a.getWorkDate());
            vo.setCheckInTime(a.getCheckInTime());
            vo.setCheckOutTime(a.getCheckOutTime());
            vo.setWorkHours(computeHours(a.getCheckInTime(), a.getCheckOutTime()));
            vo.setStatus(a.getStatus());
            vo.setUnitRemark(a.getUnitRemark());
            vo.setCorrectedBy(a.getCorrectedBy());
            vo.setCorrectedTime(a.getCorrectedTime());
            Employment employment = empMap.get(a.getEmploymentId());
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

    private Employment requireActiveEmployment(Long employmentId) {
        Employment employment = employmentMapper.selectById(employmentId);
        if (employment == null) {
            throw new BizException(ResultCode.NOT_FOUND, "雇佣记录不存在");
        }
        if (!STATUS_ACTIVE.equals(employment.getStatus())) {
            throw new BizException(ResultCode.ILLEGAL_STATE, "当前雇佣关系非生效状态，不可考勤");
        }
        return employment;
    }

    private void requireStudentOfEmployment(Long studentId, Employment employment) {
        if (!employment.getStudentId().equals(studentId)) {
            throw new BizException(ResultCode.FORBIDDEN, "无权操作", 403);
        }
    }

    private WorkAttendance requireAttendance(Long attendanceId) {
        WorkAttendance attendance = attendanceMapper.selectById(attendanceId);
        if (attendance == null) {
            throw new BizException(ResultCode.NOT_FOUND, "考勤记录不存在");
        }
        return attendance;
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