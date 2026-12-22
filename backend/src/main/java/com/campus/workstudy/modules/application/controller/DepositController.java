package com.campus.workstudy.modules.application.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.workstudy.common.context.UserContext;
import com.campus.workstudy.common.result.Result;
import com.campus.workstudy.modules.application.dto.DepositAdjustRequest;
import com.campus.workstudy.modules.application.dto.SelfRechargeRequest;
import com.campus.workstudy.modules.application.entity.DepositConfig;
import com.campus.workstudy.modules.application.entity.DepositRecord;
import com.campus.workstudy.modules.application.service.DepositService;
import com.campus.workstudy.modules.auth.entity.EmployerProfile;
import com.campus.workstudy.modules.auth.mapper.EmployerProfileMapper;
import com.campus.workstudy.security.annotation.RequireRole;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import org.springframework.util.StringUtils;
import java.util.List;

@Tag(name = "保证金")
@RestController
@RequestMapping("/api/v1/deposits")
@RequiredArgsConstructor
public class DepositController {

    private final DepositService depositService;
    private final EmployerProfileMapper employerProfileMapper;

    @Operation(summary = "保证金流水")
    @RequireRole({"ADMIN", "EMPLOYER"})
    @GetMapping("/records")
    public Result<Page<DepositRecord>> records(@RequestParam(required = false) String recordType,
                                               @RequestParam(defaultValue = "1") Long page,
                                               @RequestParam(defaultValue = "10") Long size) {
        Long employerId = null;
        if ("EMPLOYER".equals(UserContext.userType())) {
            employerId = resolveEmployerId();
        }
        return Result.ok(depositService.pageRecords(employerId, recordType, page, size));
    }

    @Operation(summary = "单位保证金账户（可用/冻结）")
    @RequireRole({"EMPLOYER"})
    @GetMapping("/balance")
    public Result<java.util.Map<String, BigDecimal>> balance() {
        Long employerId = resolveEmployerId();
        return Result.ok(java.util.Map.of(
                "available", depositService.balanceOf(employerId),
                "frozen", depositService.frozenOf(employerId)));
    }

    @Operation(summary = "单位自助充值保证金（毕业设计演示环境模拟支付）")
    @RequireRole({"EMPLOYER"})
    @PostMapping("/self-recharge")
    public Result<java.util.Map<String, Object>> selfRecharge(@Valid @RequestBody SelfRechargeRequest request) {
        Long employerId = resolveEmployerId();
        String biz = StringUtils.hasText(request.getRelateBiz()) ? request.getRelateBiz().trim()
                : "SELF_" + java.util.UUID.randomUUID().toString().replace("-", "").substring(0, 16).toUpperCase();
        depositService.recharge(UserContext.userId(), employerId, request.getAmount(), biz,
                StringUtils.hasText(request.getRemark()) ? request.getRemark() : "单位自助充值（毕业设计模拟支付）");
        return Result.ok(java.util.Map.of("available", depositService.balanceOf(employerId),
                "frozen", depositService.frozenOf(employerId)));
    }

    @Operation(summary = "管理员为单位充值保证金")
    @RequireRole({"ADMIN"})
    @PostMapping("/recharge")
    public Result<Void> recharge(@Valid @RequestBody DepositAdjustRequest request) {
        depositService.recharge(UserContext.userId(), request.getEmployerId(), request.getAmount(), request.getRelateBiz(), request.getRemark());
        return Result.ok();
    }

    @Operation(summary = "冻结保证金")
    @RequireRole({"ADMIN"})
    @PostMapping("/freeze")
    public Result<Void> freeze(@Valid @RequestBody DepositAdjustRequest request) {
        depositService.adjust(UserContext.userId(), request.getEmployerId(), "FROZEN", request.getAmount(), request.getRelateBiz(), request.getRemark());
        return Result.ok();
    }

    @Operation(summary = "解冻保证金")
    @RequireRole({"ADMIN"})
    @PostMapping("/unfreeze")
    public Result<Void> unfreeze(@Valid @RequestBody DepositAdjustRequest request) {
        depositService.adjust(UserContext.userId(), request.getEmployerId(), "UNFROZEN", request.getAmount(), request.getRelateBiz(), request.getRemark());
        return Result.ok();
    }

    @Operation(summary = "扣除保证金")
    @RequireRole({"ADMIN"})
    @PostMapping("/deduct")
    public Result<Void> deduct(@Valid @RequestBody DepositAdjustRequest request) {
        depositService.adjust(UserContext.userId(), request.getEmployerId(), "DEDUCTED", request.getAmount(), request.getRelateBiz(), request.getRemark());
        return Result.ok();
    }

    @Operation(summary = "退还保证金")
    @RequireRole({"ADMIN"})
    @PostMapping("/refund")
    public Result<Void> refund(@Valid @RequestBody DepositAdjustRequest request) {
        depositService.adjust(UserContext.userId(), request.getEmployerId(), "REFUNDED", request.getAmount(), request.getRelateBiz(), request.getRemark());
        return Result.ok();
    }

    @Operation(summary = "保证金比例配置")
    @RequireRole({"ADMIN"})
    @GetMapping("/config")
    public Result<List<DepositConfig>> listConfig() {
        return Result.ok(depositService.listConfigs());
    }

    @Operation(summary = "维护保证金比例配置")
    @RequireRole({"ADMIN"})
    @PutMapping("/config")
    public Result<Void> updateConfig(@RequestBody DepositConfig config) {
        depositService.updateConfig(UserContext.userId(), config);
        return Result.ok();
    }

    private Long resolveEmployerId() {
        EmployerProfile profile = employerProfileMapper.selectOne(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<EmployerProfile>()
                        .eq(EmployerProfile::getUserId, UserContext.userId()));
        if (profile == null) {
            throw new com.campus.workstudy.common.exception.BizException(
                    com.campus.workstudy.common.result.ResultCode.NOT_FOUND, "单位档案不存在");
        }
        return profile.getId();
    }
}
