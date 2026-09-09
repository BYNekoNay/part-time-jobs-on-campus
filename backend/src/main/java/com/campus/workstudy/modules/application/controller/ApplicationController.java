package com.campus.workstudy.modules.application.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.workstudy.common.context.UserContext;
import com.campus.workstudy.common.result.Result;
import com.campus.workstudy.modules.application.dto.ApplicationBatchReviewRequest;
import com.campus.workstudy.modules.application.dto.ApplicationConfirmRequest;
import com.campus.workstudy.modules.application.dto.ApplicationCreateRequest;
import com.campus.workstudy.modules.application.dto.ApplicationReviewRequest;
import com.campus.workstudy.modules.application.service.ApplicationService;
import com.campus.workstudy.modules.application.vo.ApplicationVO;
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

@Tag(name = "报名")
@RestController
@RequestMapping("/api/v1/applications")
@RequiredArgsConstructor
public class ApplicationController {

    private final ApplicationService applicationService;

    @Operation(summary = "提交报名")
    @RequireRole({"STUDENT"})
    @PostMapping
    public Result<Long> create(@Valid @RequestBody ApplicationCreateRequest request) {
        return Result.ok(applicationService.create(UserContext.userId(), request));
    }

    @Operation(summary = "报名列表")
    @GetMapping
    public Result<Page<ApplicationVO>> page(@RequestParam(required = false) String status,
                                            @RequestParam(required = false) String jobId,
                                            @RequestParam(defaultValue = "1") Long page,
                                            @RequestParam(defaultValue = "10") Long size) {
        return Result.ok(applicationService.page(UserContext.userId(), UserContext.userType(), status, jobId, page, size));
    }

    @Operation(summary = "报名详情")
    @GetMapping("/{id}")
    public Result<ApplicationVO> detail(@PathVariable Long id) {
        return Result.ok(applicationService.detail(UserContext.userId(), UserContext.userType(), id));
    }

    @Operation(summary = "撤销报名")
    @RequireRole({"STUDENT"})
    @PostMapping("/{id}/cancel")
    public Result<Void> cancel(@PathVariable Long id) {
        applicationService.cancel(UserContext.userId(), id);
        return Result.ok();
    }

    @Operation(summary = "单位审核报名")
    @RequireRole({"EMPLOYER"})
    @PostMapping("/review")
    public Result<Void> review(@Valid @RequestBody ApplicationReviewRequest request) {
        applicationService.review(UserContext.userId(), request);
        return Result.ok();
    }

    @Operation(summary = "单位批量审核")
    @RequireRole({"EMPLOYER"})
    @PostMapping("/batch-review")
    public Result<Integer> batchReview(@Valid @RequestBody ApplicationBatchReviewRequest request) {
        return Result.ok(applicationService.batchReview(UserContext.userId(), request));
    }

    @Operation(summary = "学生确认/拒绝录用")
    @RequireRole({"STUDENT"})
    @PostMapping("/{id}/confirm")
    public Result<Void> confirm(@PathVariable Long id, @Valid @RequestBody ApplicationConfirmRequest request) {
        applicationService.confirm(UserContext.userId(), id, request);
        return Result.ok();
    }
}