package com.campus.workstudy.modules.attendance.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.workstudy.common.context.UserContext;
import com.campus.workstudy.common.result.Result;
import com.campus.workstudy.modules.attendance.dto.LeaveAuditRequest;
import com.campus.workstudy.modules.attendance.dto.LeaveCreateRequest;
import com.campus.workstudy.modules.attendance.service.LeaveService;
import com.campus.workstudy.modules.attendance.vo.LeaveVO;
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

@Tag(name = "请假")
@RestController
@RequestMapping("/api/v1/leaves")
@RequiredArgsConstructor
public class LeaveController {

    private final LeaveService leaveService;

    @Operation(summary = "学生提交请假")
    @RequireRole({"STUDENT"})
    @PostMapping
    public Result<Long> create(@Valid @RequestBody LeaveCreateRequest request) {
        return Result.ok(leaveService.create(UserContext.userId(), request));
    }

    @Operation(summary = "请假列表")
    @GetMapping
    public Result<Page<LeaveVO>> page(@RequestParam(required = false) String status,
                                      @RequestParam(defaultValue = "1") Long page,
                                      @RequestParam(defaultValue = "10") Long size) {
        return Result.ok(leaveService.page(UserContext.userId(), UserContext.userType(), status, page, size));
    }

    @Operation(summary = "单位审核请假")
    @RequireRole({"EMPLOYER"})
    @PostMapping("/{id}/audit")
    public Result<Void> audit(@PathVariable Long id, @Valid @RequestBody LeaveAuditRequest request) {
        request.setLeaveId(id);
        leaveService.audit(UserContext.userId(), request);
        return Result.ok();
    }
}