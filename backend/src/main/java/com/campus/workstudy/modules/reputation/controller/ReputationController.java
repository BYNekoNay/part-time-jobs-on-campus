package com.campus.workstudy.modules.reputation.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.workstudy.common.context.UserContext;
import com.campus.workstudy.common.result.Result;
import com.campus.workstudy.modules.reputation.dto.ArbitrationAuditRequest;
import com.campus.workstudy.modules.reputation.dto.ArbitrationCreateRequest;
import com.campus.workstudy.modules.reputation.dto.EvaluationCreateRequest;
import com.campus.workstudy.modules.reputation.dto.EvaluationInvalidRequest;
import com.campus.workstudy.modules.reputation.service.ReputationService;
import com.campus.workstudy.modules.reputation.vo.ArbitrationVO;
import com.campus.workstudy.modules.reputation.vo.EvaluationVO;
import com.campus.workstudy.modules.reputation.vo.ReputationVO;
import com.campus.workstudy.security.annotation.RequireRole;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "信誉评价与仲裁")
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class ReputationController {

    private final ReputationService reputationService;

    @Operation(summary = "评价列表")
    @GetMapping("/evaluations")
    public Result<Page<EvaluationVO>> pageEvaluations(@RequestParam(required = false) String status,
                                                      @RequestParam(defaultValue = "1") Long page,
                                                      @RequestParam(defaultValue = "10") Long size) {
        return Result.ok(reputationService.pageEvaluations(UserContext.userId(), UserContext.userType(), status, page, size));
    }

    @Operation(summary = "提交评价")
    @RequireRole({"STUDENT", "EMPLOYER"})
    @PostMapping("/evaluations")
    public Result<Long> createEvaluation(@Valid @RequestBody EvaluationCreateRequest request) {
        return Result.ok(reputationService.createEvaluation(UserContext.userId(), request));
    }

    @Operation(summary = "管理员标记评价无效")
    @RequireRole({"ADMIN"})
    @PostMapping("/evaluations/{id}/invalid")
    public Result<Void> invalidateEvaluation(@PathVariable Long id, @Valid @RequestBody EvaluationInvalidRequest request) {
        reputationService.invalidateEvaluation(UserContext.userId(), id, request);
        return Result.ok();
    }

    @Operation(summary = "我的信誉分")
    @GetMapping("/reputation")
    public Result<ReputationVO> myReputation() {
        return Result.ok(reputationService.myReputation(UserContext.userId(), UserContext.userType()));
    }

    @Operation(summary = "查询指定对象信誉分")
    @GetMapping("/reputation/{targetType}/{targetId}")
    public Result<ReputationVO> reputationByTarget(@PathVariable String targetType, @PathVariable Long targetId) {
        return Result.ok(reputationService.reputationByTarget(UserContext.userId(), UserContext.userType(), targetType, targetId));
    }

    @Operation(summary = "仲裁申请列表")
    @GetMapping("/arbitrations")
    public Result<Page<ArbitrationVO>> pageArbitrations(@RequestParam(required = false) String status,
                                                        @RequestParam(defaultValue = "1") Long page,
                                                        @RequestParam(defaultValue = "10") Long size) {
        return Result.ok(reputationService.pageArbitrations(UserContext.userId(), UserContext.userType(), status, page, size));
    }

    @Operation(summary = "提交仲裁申请")
    @RequireRole({"STUDENT", "EMPLOYER"})
    @PostMapping("/arbitrations")
    public Result<Long> createArbitration(@Valid @RequestBody ArbitrationCreateRequest request) {
        return Result.ok(reputationService.createArbitration(UserContext.userId(), request));
    }

    @Operation(summary = "管理员审核仲裁")
    @RequireRole({"ADMIN"})
    @PostMapping("/arbitrations/{id}/audit")
    public Result<Void> auditArbitration(@PathVariable Long id, @Valid @RequestBody ArbitrationAuditRequest request) {
        reputationService.auditArbitration(UserContext.userId(), id, request);
        return Result.ok();
    }
}