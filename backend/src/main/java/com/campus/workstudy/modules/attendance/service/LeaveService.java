package com.campus.workstudy.modules.attendance.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.workstudy.modules.attendance.dto.LeaveAuditRequest;
import com.campus.workstudy.modules.attendance.dto.LeaveCreateRequest;
import com.campus.workstudy.modules.attendance.vo.LeaveVO;

public interface LeaveService {

    Long create(Long userId, LeaveCreateRequest request);

    Page<LeaveVO> page(Long userId, String userType, String status, Long page, Long size);

    void audit(Long userId, LeaveAuditRequest request);
}