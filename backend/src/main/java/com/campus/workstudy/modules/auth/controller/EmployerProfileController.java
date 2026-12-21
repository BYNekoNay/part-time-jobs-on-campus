package com.campus.workstudy.modules.auth.controller;

import com.campus.workstudy.common.context.UserContext;
import com.campus.workstudy.common.result.Result;
import com.campus.workstudy.modules.auth.admin.service.EmployerAdminService;
import com.campus.workstudy.modules.auth.dto.EmployerResubmitRequest;
import com.campus.workstudy.security.annotation.RequireRole;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "单位档案")
@RestController
@RequestMapping("/api/v1/employers")
@RequiredArgsConstructor
public class EmployerProfileController {

    private final EmployerAdminService employerAdminService;

    @Operation(summary = "被驳回单位修改资料后重新提交审核")
    @RequireRole({"EMPLOYER"})
    @PostMapping("/profile/resubmit")
    public Result<Void> resubmit(@Valid @RequestBody EmployerResubmitRequest request) {
        employerAdminService.resubmit(UserContext.userId(), request);
        return Result.ok();
    }
}
