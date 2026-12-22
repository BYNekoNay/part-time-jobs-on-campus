package com.campus.workstudy.modules.application.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.workstudy.common.context.UserContext;
import com.campus.workstudy.common.result.Result;
import com.campus.workstudy.security.annotation.RequireRole;
import com.campus.workstudy.modules.application.service.EmploymentService;
import com.campus.workstudy.modules.application.vo.EmploymentVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "雇佣")
@RestController
@RequestMapping("/api/v1/employments")
@RequiredArgsConstructor
public class EmploymentController {

    private final EmploymentService employmentService;

    @Operation(summary = "雇佣记录列表")
    @GetMapping
    public Result<Page<EmploymentVO>> page(@RequestParam(required = false) String status,
                                           @RequestParam(defaultValue = "1") Long page,
                                           @RequestParam(defaultValue = "10") Long size) {
        return Result.ok(employmentService.page(UserContext.userId(), UserContext.userType(), status, page, size));
    }

    @Operation(summary = "雇佣详情")
    @GetMapping("/{id}")
    public Result<EmploymentVO> detail(@PathVariable Long id) {
        return Result.ok(employmentService.detail(UserContext.userId(), UserContext.userType(), id));
    }

    @Operation(summary = "学生申请退出雇佣")
    @RequireRole({"STUDENT"})
    @PostMapping("/{id}/exit")
    public Result<Void> requestExit(@PathVariable Long id, @RequestBody(required = false) java.util.Map<String, String> body) {
        String reason = body == null ? null : body.get("reason");
        employmentService.requestExit(UserContext.userId(), id, reason);
        return Result.ok();
    }

    @Operation(summary = "单位审批退出雇佣")
    @RequireRole({"EMPLOYER"})
    @PostMapping("/{id}/exit/audit")
    public Result<Void> auditExit(@PathVariable Long id, @RequestParam boolean approved) {
        employmentService.auditExit(UserContext.userId(), id, approved);
        return Result.ok();
    }

    @Operation(summary = "单位结束雇佣")
    @RequireRole({"EMPLOYER"})
    @PostMapping("/{id}/terminate")
    public Result<Void> terminate(@PathVariable Long id) {
        employmentService.terminate(UserContext.userId(), id);
        return Result.ok();
    }
}

