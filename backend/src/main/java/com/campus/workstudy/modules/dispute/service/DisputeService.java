package com.campus.workstudy.modules.dispute.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.workstudy.modules.dispute.dto.DisputeAcceptRequest;
import com.campus.workstudy.modules.dispute.dto.DisputeCreateRequest;
import com.campus.workstudy.modules.dispute.dto.DisputeResolveRequest;
import com.campus.workstudy.modules.dispute.dto.DisputeStatementRequest;
import com.campus.workstudy.modules.dispute.vo.DisputeVO;

public interface DisputeService {

    Long create(Long userId, DisputeCreateRequest request);

    void submitStatement(Long userId, Long disputeId, DisputeStatementRequest request);

    void accept(Long userId, Long disputeId, DisputeAcceptRequest request);

    void resolve(Long userId, Long disputeId, DisputeResolveRequest request);

    Page<DisputeVO> page(Long userId, String userType, String status, Long page, Long size);
}