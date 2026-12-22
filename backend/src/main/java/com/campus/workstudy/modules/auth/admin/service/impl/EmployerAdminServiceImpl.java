package com.campus.workstudy.modules.auth.admin.service.impl;

import com.campus.workstudy.common.util.PageUtil;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.workstudy.common.exception.BizException;
import com.campus.workstudy.common.result.ResultCode;
import com.campus.workstudy.modules.auth.admin.dto.EmployerAuditRequest;
import com.campus.workstudy.modules.auth.admin.service.EmployerAdminService;
import com.campus.workstudy.modules.auth.admin.vo.EmployerAdminVO;
import com.campus.workstudy.modules.auth.dto.EmployerResubmitRequest;
import com.campus.workstudy.modules.auth.entity.EmployerProfile;
import com.campus.workstudy.modules.auth.mapper.EmployerProfileMapper;
import com.campus.workstudy.modules.notice.service.MessageService;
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
    private final MessageService messageService;

    @Override
    public Page<EmployerAdminVO> page(String status, long page, long size) {
        var wrapper = Wrappers.<EmployerProfile>lambdaQuery()
                .eq(StringUtils.hasText(status), EmployerProfile::getStatus, status)
                .orderByDesc(EmployerProfile::getId);
        Page<EmployerProfile> paged = employerProfileMapper.selectPage(PageUtil.of(page, size), wrapper);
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
        boolean approved = Boolean.TRUE.equals(request.getApproved());
        if (!approved && !StringUtils.hasText(request.getRejectReason())) {
            throw new BizException(ResultCode.BAD_REQUEST, "驳回必须填写原因");
        }
        int rows = employerProfileMapper.update(null, new LambdaUpdateWrapper<EmployerProfile>()
                .eq(EmployerProfile::getId, id)
                .eq(EmployerProfile::getStatus, STATUS_PENDING)
                .set(EmployerProfile::getStatus, approved ? STATUS_APPROVED : STATUS_REJECTED)
                .set(EmployerProfile::getRejectReason, approved ? null : request.getRejectReason())
                .set(EmployerProfile::getAuditTime, java.time.LocalDateTime.now()));
        if (rows == 0) {
            throw new BizException(ResultCode.ILLEGAL_STATE, "单位状态已变化，请刷新后重试");
        }
        if (messageService != null) {
            messageService.notifyEmployer(id, "EMPLOYER_AUDIT", "单位资质审核结果",
                    approved ? "你单位的资质审核已通过，可发布岗位。" : "你单位的资质审核被驳回：" + request.getRejectReason() + "，可修改资料后重新提交。",
                    id);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void resubmit(Long userId, EmployerResubmitRequest request) {
        EmployerProfile profile = employerProfileMapper.selectOne(Wrappers.<EmployerProfile>lambdaQuery()
                .eq(EmployerProfile::getUserId, userId).last("LIMIT 1"));
        if (profile == null) {
            throw new BizException(ResultCode.NOT_FOUND, "单位档案不存在");
        }
        if (!STATUS_REJECTED.equals(profile.getStatus())) {
            throw new BizException(ResultCode.ILLEGAL_STATE, "仅审核被驳回的单位可修改资料重提");
        }
        int rows = employerProfileMapper.update(null, new LambdaUpdateWrapper<EmployerProfile>()
                .eq(EmployerProfile::getId, profile.getId())
                .eq(EmployerProfile::getStatus, STATUS_REJECTED)
                .set(EmployerProfile::getUnitType, request.getUnitType())
                .set(EmployerProfile::getCategory, request.getCategory())
                .set(EmployerProfile::getContactName, request.getContactName())
                .set(EmployerProfile::getContactPhone, request.getContactPhone())
                .set(EmployerProfile::getStatus, STATUS_PENDING)
                .set(EmployerProfile::getRejectReason, null)
                .set(EmployerProfile::getAuditTime, null));
        if (rows == 0) {
            throw new BizException(ResultCode.ILLEGAL_STATE, "单位状态已变化，请刷新后重试");
        }
        messageService.notifyAdmins("EMPLOYER_AUDIT", "单位资料重新提交待审核",
                "单位《" + profile.getUnitName() + "》修改资料后重新提交审核，请及时处理。", profile.getId());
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