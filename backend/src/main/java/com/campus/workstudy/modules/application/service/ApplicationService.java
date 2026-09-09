package com.campus.workstudy.modules.application.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.workstudy.modules.application.dto.AppealAuditRequest;
import com.campus.workstudy.modules.application.dto.AppealCreateRequest;
import com.campus.workstudy.modules.application.dto.ApplicationBatchReviewRequest;
import com.campus.workstudy.modules.application.dto.ApplicationConfirmRequest;
import com.campus.workstudy.modules.application.dto.ApplicationCreateRequest;
import com.campus.workstudy.modules.application.dto.ApplicationReviewRequest;
import com.campus.workstudy.modules.application.vo.AppealVO;
import com.campus.workstudy.modules.application.vo.ApplicationVO;

public interface ApplicationService {

    Long create(Long userId, ApplicationCreateRequest request);

    Page<ApplicationVO> page(Long userId, String userType, String status, String jobId, Long page, Long size);

    ApplicationVO detail(Long userId, String userType, Long applicationId);

    void cancel(Long userId, Long applicationId);

    void review(Long userId, ApplicationReviewRequest request);

    int batchReview(Long userId, ApplicationBatchReviewRequest request);

    void confirm(Long userId, Long applicationId, ApplicationConfirmRequest request);

    Long submitAppeal(Long userId, AppealCreateRequest request);

    Page<AppealVO> pageAppeals(Long userId, String userType, String status, Long page, Long size);

    void auditAppeal(Long userId, AppealAuditRequest request);

    /**
     * 释放已过确认截止时间的报名名额（定时任务/惰性调用）。
     */
    int releaseExpiredConfirmations();
}