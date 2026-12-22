package com.campus.workstudy.modules.salary.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.workstudy.common.context.UserContext;
import com.campus.workstudy.common.result.Result;
import com.campus.workstudy.modules.salary.dto.SalaryAppealAuditRequest;
import com.campus.workstudy.modules.salary.dto.SalaryAppealRequest;
import com.campus.workstudy.modules.salary.dto.SalaryAuditRequest;
import com.campus.workstudy.modules.salary.dto.SalaryCreateRequest;
import com.campus.workstudy.modules.salary.dto.SalaryPayRequest;
import com.campus.workstudy.modules.salary.service.SalaryService;
import com.campus.workstudy.modules.salary.vo.SalaryAppealVO;
import com.campus.workstudy.modules.salary.vo.SalarySettlementVO;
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

@Tag(name = "工资结算")
@RestController
@RequestMapping("/api/v1/salaries")
@RequiredArgsConstructor
public class SalaryController {

    private final SalaryService salaryService;

    @Operation(summary = "工资结算单列表")
    @GetMapping
    public Result<Page<SalarySettlementVO>> page(@RequestParam(required = false) String status,
                                                 @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
                                                 @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
                                                 @RequestParam(defaultValue = "1") Long page,
                                                 @RequestParam(defaultValue = "10") Long size) {
        return Result.ok(salaryService.page(UserContext.userId(), UserContext.userType(),
                status, startDate, endDate, page, size));
    }

    @Operation(summary = "导出工资结算单 CSV")
    @GetMapping("/export")
    public org.springframework.http.ResponseEntity<byte[]> export(@RequestParam(required = false) String status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        String csv = salaryService.exportCsv(UserContext.userId(), UserContext.userType(), status, startDate, endDate);
        byte[] body = ("\uFEFF" + csv).getBytes(java.nio.charset.StandardCharsets.UTF_8);
        return org.springframework.http.ResponseEntity.ok()
                .header("Content-Disposition", "attachment; filename=salaries.csv")
                .contentType(org.springframework.http.MediaType.parseMediaType("text/csv;charset=UTF-8"))
                .body(body);
    }

    @Operation(summary = "单位生成结算单")
    @RequireRole({"EMPLOYER"})
    @PostMapping
    public Result<Long> create(@Valid @RequestBody SalaryCreateRequest request) {
        return Result.ok(salaryService.create(UserContext.userId(), request));
    }

    @Operation(summary = "单位提交结算单送审")
    @RequireRole({"EMPLOYER"})
    @PostMapping("/{id}/submit")
    public Result<Void> submit(@PathVariable Long id) {
        salaryService.submit(UserContext.userId(), id);
        return Result.ok();
    }

    @Operation(summary = "管理员审核结算单")
    @RequireRole({"ADMIN"})
    @PostMapping("/{id}/audit")
    public Result<Void> audit(@PathVariable Long id, @Valid @RequestBody SalaryAuditRequest request) {
        salaryService.audit(UserContext.userId(), id, request);
        return Result.ok();
    }

    @Operation(summary = "管理员发放工资")
    @RequireRole({"ADMIN"})
    @PostMapping("/{id}/pay")
    public Result<Void> pay(@PathVariable Long id, @Valid @RequestBody SalaryPayRequest request) {
        salaryService.pay(UserContext.userId(), id, request);
        return Result.ok();
    }

    @Operation(summary = "学生确认收到工资")
    @RequireRole({"STUDENT"})
    @PostMapping("/{id}/confirm")
    public Result<Void> confirm(@PathVariable Long id) {
        salaryService.confirm(UserContext.userId(), id);
        return Result.ok();
    }

    @Operation(summary = "学生工资申诉")
    @RequireRole({"STUDENT"})
    @PostMapping("/{id}/appeal")
    public Result<Long> appeal(@PathVariable Long id, @Valid @RequestBody SalaryAppealRequest request) {
        return Result.ok(salaryService.appeal(UserContext.userId(), id, request));
    }

    @Operation(summary = "工资申诉列表")
    @GetMapping("/appeals")
    public Result<Page<SalaryAppealVO>> pageAppeals(@RequestParam(required = false) String status,
                                                    @RequestParam(defaultValue = "1") Long page,
                                                    @RequestParam(defaultValue = "10") Long size) {
        return Result.ok(salaryService.pageAppeals(UserContext.userId(), UserContext.userType(), status, page, size));
    }

    @Operation(summary = "管理员处理工资申诉")
    @RequireRole({"ADMIN"})
    @PostMapping("/appeals/{id}/audit")
    public Result<Void> auditAppeal(@PathVariable Long id, @Valid @RequestBody SalaryAppealAuditRequest request) {
        salaryService.auditAppeal(UserContext.userId(), id, request);
        return Result.ok();
    }
}