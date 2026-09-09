package com.campus.workstudy.modules.application.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.workstudy.common.exception.BizException;
import com.campus.workstudy.common.result.ResultCode;
import com.campus.workstudy.modules.application.entity.Employment;
import com.campus.workstudy.modules.application.mapper.EmploymentMapper;
import com.campus.workstudy.modules.application.service.EmploymentService;
import com.campus.workstudy.modules.application.vo.EmploymentVO;
import com.campus.workstudy.modules.auth.entity.EmployerProfile;
import com.campus.workstudy.modules.auth.entity.StudentProfile;
import com.campus.workstudy.modules.auth.mapper.EmployerProfileMapper;
import com.campus.workstudy.modules.auth.mapper.StudentProfileMapper;
import com.campus.workstudy.modules.job.entity.JobPosition;
import com.campus.workstudy.modules.job.mapper.JobPositionMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class EmploymentServiceImpl implements EmploymentService {

    private static final String ROLE_ADMIN = "ADMIN";
    private static final String ROLE_EMPLOYER = "EMPLOYER";
    private static final String ROLE_STUDENT = "STUDENT";

    private final EmploymentMapper employmentMapper;
    private final JobPositionMapper jobPositionMapper;
    private final StudentProfileMapper studentProfileMapper;
    private final EmployerProfileMapper employerProfileMapper;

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
        Page<Employment> paged = employmentMapper.selectPage(new Page<>(page, size), wrapper);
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