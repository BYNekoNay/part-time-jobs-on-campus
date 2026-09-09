package com.campus.workstudy.modules.job.service;

import com.campus.workstudy.modules.job.dto.JobCategoryRequest;
import com.campus.workstudy.modules.job.vo.JobCategoryVO;

import java.util.List;

public interface JobCategoryService {

    List<JobCategoryVO> listAll();

    JobCategoryVO create(Long userId, JobCategoryRequest request);

    void delete(Long userId, Long id);
}