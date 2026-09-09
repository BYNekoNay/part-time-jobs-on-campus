package com.campus.workstudy.modules.attendance.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.workstudy.modules.attendance.dto.WorkhourAppealAuditRequest;
import com.campus.workstudy.modules.attendance.dto.WorkhourAppealRequest;
import com.campus.workstudy.modules.attendance.vo.WorkhourAppealVO;
import com.campus.workstudy.modules.attendance.vo.WorkhourVO;

import java.time.LocalDate;

public interface WorkhourService {

    Page<WorkhourVO> query(Long userId, String userType, String period, LocalDate date,
                           Long employmentId, String status, Long page, Long size);

    void confirm(Long userId, Long workhourId);

    Long appeal(Long userId, Long workhourId, WorkhourAppealRequest request);

    Page<WorkhourAppealVO> pageAppeals(Long userId, String userType, String status, Long page, Long size);

    void auditAppeal(Long userId, Long appealId, WorkhourAppealAuditRequest request);
}