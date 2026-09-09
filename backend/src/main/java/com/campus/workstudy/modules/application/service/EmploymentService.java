package com.campus.workstudy.modules.application.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.workstudy.modules.application.vo.EmploymentVO;

public interface EmploymentService {

    Page<EmploymentVO> page(Long userId, String userType, String status, Long page, Long size);

    EmploymentVO detail(Long userId, String userType, Long employmentId);
}