package com.campus.workstudy.modules.reputation.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.workstudy.modules.reputation.dto.ArbitrationAuditRequest;
import com.campus.workstudy.modules.reputation.dto.ArbitrationCreateRequest;
import com.campus.workstudy.modules.reputation.dto.EvaluationCreateRequest;
import com.campus.workstudy.modules.reputation.dto.EvaluationInvalidRequest;
import com.campus.workstudy.modules.reputation.vo.ArbitrationVO;
import com.campus.workstudy.modules.reputation.vo.EvaluationVO;
import com.campus.workstudy.modules.reputation.vo.ReputationVO;

public interface ReputationService {

    Long createEvaluation(Long userId, EvaluationCreateRequest request);

    void invalidateEvaluation(Long userId, Long evaluationId, EvaluationInvalidRequest request);

    Page<EvaluationVO> pageEvaluations(Long userId, String userType, String status, Long page, Long size);

    ReputationVO myReputation(Long userId, String userType);

    ReputationVO reputationByTarget(Long userId, String userType, String targetType, Long targetId);

    Long createArbitration(Long userId, ArbitrationCreateRequest request);

    Page<ArbitrationVO> pageArbitrations(Long userId, String userType, String status, Long page, Long size);

    void auditArbitration(Long userId, Long arbitrationId, ArbitrationAuditRequest request);
}