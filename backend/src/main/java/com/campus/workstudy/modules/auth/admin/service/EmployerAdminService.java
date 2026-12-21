package com.campus.workstudy.modules.auth.admin.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.workstudy.modules.auth.admin.dto.EmployerAuditRequest;
import com.campus.workstudy.modules.auth.admin.vo.EmployerAdminVO;
import com.campus.workstudy.modules.auth.dto.EmployerResubmitRequest;

public interface EmployerAdminService {

    Page<EmployerAdminVO> page(String status, long page, long size);

    void audit(Long adminUserId, Long id, EmployerAuditRequest request);

    void resubmit(Long userId, EmployerResubmitRequest request);
}