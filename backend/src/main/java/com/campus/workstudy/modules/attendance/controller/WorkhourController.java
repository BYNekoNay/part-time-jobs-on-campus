package com.campus.workstudy.modules.attendance.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.workstudy.common.context.UserContext;
import com.campus.workstudy.common.result.Result;
import com.campus.workstudy.modules.attendance.dto.WorkhourAppealAuditRequest;
import com.campus.workstudy.modules.attendance.dto.WorkhourAppealRequest;
import com.campus.workstudy.modules.attendance.service.WorkhourService;
import com.campus.workstudy.modules.attendance.vo.WorkhourAppealVO;
import com.campus.workstudy.modules.attendance.vo.WorkhourVO;
import com.campus.workstudy.security.annotation.RequireRole;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@Tag(name = "工时")
@RestController
@RequestMapping("/api/v1/workhours")
@RequiredArgsConstructor
public class WorkhourController {

    private final WorkhourService workhourService;

    @Operation(summary = "工时查询（日/周/月）")
    @GetMapping
    public Result<Page<WorkhourVO>> query(@RequestParam(required = false) String period,
                                          @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                                          @RequestParam(required = false) Long employmentId,
                                          @RequestParam(required = false) String status,
                                          @RequestParam(defaultValue = "1") Long page,
                                          @RequestParam(defaultValue = "10") Long size) {
        return Result.ok(workhourService.query(UserContext.userId(), UserContext.userType(),
                period, date, employmentId, status, page, size));
    }

    @Operation(summary = "按周期批量确认日工时（周/月视图）")
    @RequireRole({"EMPLOYER"})
    @PostMapping("/confirm-period")
    public Result<Integer> confirmPeriod(@RequestParam Long employmentId,
                                         @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate start,
                                         @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate end) {
        return Result.ok(workhourService.confirmPeriod(UserContext.userId(), employmentId, start, end));
    }

    @Operation(summary = "单位确认日工时")
    @RequireRole({"EMPLOYER"})
    @PostMapping("/{id}/confirm")
    public Result<Void> confirm(@PathVariable Long id) {
        workhourService.confirm(UserContext.userId(), id);
        return Result.ok();
    }

    @Operation(summary = "学生工时申诉")
    @RequireRole({"STUDENT"})
    @PostMapping("/{id}/appeal")
    public Result<Long> appeal(@PathVariable Long id, @Valid @RequestBody WorkhourAppealRequest request) {
        return Result.ok(workhourService.appeal(UserContext.userId(), id, request));
    }

    @Operation(summary = "工时申诉列表")
    @GetMapping("/appeals")
    public Result<Page<WorkhourAppealVO>> pageAppeals(@RequestParam(required = false) String status,
                                                      @RequestParam(defaultValue = "1") Long page,
                                                      @RequestParam(defaultValue = "10") Long size) {
        return Result.ok(workhourService.pageAppeals(UserContext.userId(), UserContext.userType(), status, page, size));
    }

    @Operation(summary = "管理员处理工时申诉")
    @RequireRole({"ADMIN"})
    @PostMapping("/appeals/{id}/audit")
    public Result<Void> auditAppeal(@PathVariable Long id, @Valid @RequestBody WorkhourAppealAuditRequest request) {
        workhourService.auditAppeal(UserContext.userId(), id, request);
        return Result.ok();
    }
}