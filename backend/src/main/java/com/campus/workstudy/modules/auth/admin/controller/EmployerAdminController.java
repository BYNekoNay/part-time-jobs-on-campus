package com.campus.workstudy.modules.auth.admin.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.workstudy.common.context.UserContext;
import com.campus.workstudy.common.result.Result;
import com.campus.workstudy.modules.auth.admin.dto.EmployerAuditRequest;
import com.campus.workstudy.modules.auth.admin.service.EmployerAdminService;
import com.campus.workstudy.modules.auth.admin.vo.EmployerAdminVO;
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

@Tag(name = "单位审核")
@RestController
@RequestMapping("/api/v1/admin/employers")
@RequireRole({"ADMIN"})
@RequiredArgsConstructor
public class EmployerAdminController {

    private final EmployerAdminService employerAdminService;

    @Operation(summary = "单位列表")
    @GetMapping
    public Result<Page<EmployerAdminVO>> page(@RequestParam(required = false) String status,
                                              @RequestParam(defaultValue = "1") Long page,
                                              @RequestParam(defaultValue = "10") Long size) {
        return Result.ok(employerAdminService.page(status, page, size));
    }

    @Operation(summary = "单位审核（通过/驳回）")
    @PostMapping("/{id}/audit")
    public Result<Void> audit(@PathVariable Long id, @Valid @RequestBody EmployerAuditRequest request) {
        employerAdminService.audit(UserContext.userId(), id, request);
        return Result.ok();
    }
}