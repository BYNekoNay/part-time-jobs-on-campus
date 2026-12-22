package com.campus.workstudy.modules.job.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.workstudy.modules.job.dto.JobAuditRequest;
import com.campus.workstudy.modules.job.dto.JobBatchAuditRequest;
import com.campus.workstudy.modules.job.dto.JobCreateRequest;
import com.campus.workstudy.modules.job.dto.JobFavoriteRequest;
import com.campus.workstudy.modules.job.dto.JobQueryRequest;
import com.campus.workstudy.modules.job.dto.JobUpdateRequest;
import com.campus.workstudy.modules.job.vo.JobFavoriteVO;
import com.campus.workstudy.modules.job.vo.JobVO;

public interface JobService {

    Page<JobVO> search(Long userId, String userType, JobQueryRequest request);

    JobVO detail(Long userId, String userType, Long jobId);

    Long create(Long userId, JobCreateRequest request);

    void update(Long userId, Long jobId, JobUpdateRequest request);

    void offline(Long userId, Long jobId);

    void delete(Long userId, Long jobId);

    void audit(Long userId, JobAuditRequest request);

    int batchAudit(Long userId, JobBatchAuditRequest request);

    void favorite(Long userId, JobFavoriteRequest request);

    void unfavorite(Long userId, Long favoriteId);

    /** 按岗位 id 取消收藏 */
    void unfavoriteByJob(Long userId, Long jobId);

    Page<JobFavoriteVO> myFavorites(Long userId, Long page, Long size);
}
