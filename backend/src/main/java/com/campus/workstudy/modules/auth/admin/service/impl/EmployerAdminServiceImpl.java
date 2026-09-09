package com.campus.workstudy.modules.auth.admin.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.workstudy.common.exception.BizException;
import com.campus.workstudy.common.result.ResultCode;
import com.campus.workstudy.modules.auth.admin.dto.EmployerAuditRequest;
import com.campus.workstudy.modules.auth.admin.service.EmployerAdminService;
import com.campus.workstudy.modules.auth.admin.vo.EmployerAdminVO;
import com.campus.workstudy.modules.auth.entity.EmployerProfile;
import com.campus.workstudy.modules.auth.mapper.EmployerProfileMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class EmployerAdminServiceImpl implements EmployerAdminService {

    private static final String STATUS_PENDING = "PENDING_REVIEW";
    private static final String STATUS_APPROVED = "APPROVED";
    private static final String STATUS_REJECTED = "REJECTED";
    private static final String STATUS_BLACKLISTED = "BLACKLISTED";

    private final EmployerProfileMapper employerProfileMapper;

    @Override
    public Page<EmployerAdminVO> page(String status, long page, long size) {
        var wrapper = Wrappers.<EmployerProfile>lambdaQuery()
                .eq(StringUtils.hasText(status), EmployerProfile::getStatus, status)
                .orderByDesc(EmployerProfile::getId);
        Page<EmployerProfile> paged = employerProfileMapper.selectPage(new Page<>(page, size), wrapper);
        Page<EmployerAdminVO> voPage = new Page<>(paged.getCurrent(), paged.getSize(), paged.getTotal());
        voPage.setRecords(paged.getRecords().stream().map(this::toVO).toList());
        return voPage;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void audit(Long adminUserId, Long id, EmployerAuditRequest request) {
        EmployerProfile profile = employerProfileMapper.selectById(id);
        if (profile == null) {
            throw new BizException(ResultCode.NOT_FOUND, "单位档案不存在");
        }
        if (!STATUS_PENDING.equals(profile.getStatus())) {
            throw new BizException(ResultCode.ILLEGAL_STATE, "仅待审核单位可审核");
        }
        EmployerProfile update = new EmployerProfile();
        update.setId(id);
        if (Boolean.TRUE.equals(request.getApproved())) {
            update.setStatus(STATUS_APPROVED);
            update.setRejectReason(null);
        } else {
            update.setStatus(STATUS_REJECTED);
            update.setRejectReason(request.getRejectReason());
        }
        employerProfileMapper.updateById(update);
    }

    private EmployerAdminVO toVO(EmployerProfile p) {
        EmployerAdminVO vo = new EmployerAdminVO();
        vo.setId(p.getId());
        vo.setUserId(p.getUserId());
        vo.setUnitName(p.getUnitName());
        vo.setUnitType(p.getUnitType());
        vo.setCategory(p.getCategory());
        vo.setContactName(p.getContactName());
        vo.setContactPhone(p.getContactPhone());
        vo.setStatus(p.getStatus());
        vo.setRejectReason(p.getRejectReason());
        vo.setReputationLevel(p.getReputationLevel());
        vo.setReputationScore(p.getReputationScore());
        vo.setCreateTime(p.getCreateTime());
        return vo;
    }
}