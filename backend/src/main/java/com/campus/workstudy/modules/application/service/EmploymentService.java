package com.campus.workstudy.modules.application.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.workstudy.modules.application.vo.EmploymentVO;

public interface EmploymentService {

    Page<EmploymentVO> page(Long userId, String userType, String status, Long page, Long size);

    EmploymentVO detail(Long userId, String userType, Long employmentId);

    /** 学生申请退出雇佣：ACTIVE → EXIT_PENDING */
    void requestExit(Long userId, Long employmentId, String reason);

    /** 单位审批退出：同意 → EXITED（释放名额），拒绝 → 回 ACTIVE */
    void auditExit(Long userId, Long employmentId, boolean approved);

    /** 单位终止雇佣：ACTIVE/EXIT_PENDING → COMPLETED（释放名额） */
    void terminate(Long userId, Long employmentId);
}
