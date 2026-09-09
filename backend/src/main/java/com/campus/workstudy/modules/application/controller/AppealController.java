package com.campus.workstudy.modules.application.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.workstudy.common.context.UserContext;
import com.campus.workstudy.common.result.Result;
import com.campus.workstudy.modules.application.dto.AppealAuditRequest;
import com.campus.workstudy.modules.application.dto.AppealCreateRequest;
import com.campus.workstudy.modules.application.service.ApplicationService;
import com.campus.workstudy.modules.application.vo.AppealVO;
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

@Tag(name = "报名申诉")
@RestController
@RequestMapping("/api/v1/appeals")
@RequiredArgsConstructor
public class AppealController {

    private final ApplicationService applicationService;

    @Operation(summary = "提交报名申诉")
    @RequireRole({"STUDENT"})
    @PostMapping
    public Result<Long> create(@Valid @RequestBody AppealCreateRequest request) {
        return Result.ok(applicationService.submitAppeal(UserContext.userId(), request));
    }

    @Operation(summary = "申诉列表")
    @RequireRole({"STUDENT", "ADMIN"})
    @GetMapping
    public Result<Page<AppealVO>> page(@RequestParam(required = false) String status,
                                       @RequestParam(defaultValue = "1") Long page,
                                       @RequestParam(defaultValue = "10") Long size) {
        return Result.ok(applicationService.pageAppeals(UserContext.userId(), UserContext.userType(), status, page, size));
    }

    @Operation(summary = "处理报名申诉")
    @RequireRole({"ADMIN"})
    @PostMapping("/{id}/audit")
    public Result<Void> audit(@PathVariable Long id, @Valid @RequestBody AppealAuditRequest request) {
        request.setAppealId(id);
        applicationService.auditAppeal(UserContext.userId(), request);
        return Result.ok();
    }
}