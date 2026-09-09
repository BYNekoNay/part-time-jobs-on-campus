package com.campus.workstudy.modules.dispute.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.workstudy.common.context.UserContext;
import com.campus.workstudy.common.result.Result;
import com.campus.workstudy.modules.dispute.dto.DisputeAcceptRequest;
import com.campus.workstudy.modules.dispute.dto.DisputeCreateRequest;
import com.campus.workstudy.modules.dispute.dto.DisputeResolveRequest;
import com.campus.workstudy.modules.dispute.dto.DisputeStatementRequest;
import com.campus.workstudy.modules.dispute.service.DisputeService;
import com.campus.workstudy.modules.dispute.vo.DisputeVO;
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

@Tag(name = "劳动纠纷")
@RestController
@RequestMapping("/api/v1/disputes")
@RequiredArgsConstructor
public class DisputeController {

    private final DisputeService disputeService;

    @Operation(summary = "纠纷列表")
    @GetMapping
    public Result<Page<DisputeVO>> page(@RequestParam(required = false) String status,
                                        @RequestParam(defaultValue = "1") Long page,
                                        @RequestParam(defaultValue = "10") Long size) {
        return Result.ok(disputeService.page(UserContext.userId(), UserContext.userType(), status, page, size));
    }

    @Operation(summary = "发起纠纷")
    @RequireRole({"STUDENT", "EMPLOYER"})
    @PostMapping
    public Result<Long> create(@Valid @RequestBody DisputeCreateRequest request) {
        return Result.ok(disputeService.create(UserContext.userId(), request));
    }

    @Operation(summary = "对方提交说明")
    @RequireRole({"STUDENT", "EMPLOYER"})
    @PostMapping("/{id}/statement")
    public Result<Void> statement(@PathVariable Long id, @Valid @RequestBody DisputeStatementRequest request) {
        disputeService.submitStatement(UserContext.userId(), id, request);
        return Result.ok();
    }

    @Operation(summary = "管理员受理纠纷")
    @RequireRole({"ADMIN"})
    @PostMapping("/{id}/accept")
    public Result<Void> accept(@PathVariable Long id, @Valid @RequestBody DisputeAcceptRequest request) {
        disputeService.accept(UserContext.userId(), id, request);
        return Result.ok();
    }

    @Operation(summary = "调解完成")
    @RequireRole({"ADMIN"})
    @PostMapping("/{id}/resolve")
    public Result<Void> resolve(@PathVariable Long id, @Valid @RequestBody DisputeResolveRequest request) {
        disputeService.resolve(UserContext.userId(), id, request);
        return Result.ok();
    }
}