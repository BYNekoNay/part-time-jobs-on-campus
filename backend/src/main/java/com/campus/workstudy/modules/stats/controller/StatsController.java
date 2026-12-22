package com.campus.workstudy.modules.stats.controller;

import com.campus.workstudy.common.context.UserContext;
import com.campus.workstudy.common.result.Result;
import com.campus.workstudy.modules.stats.service.StatsService;
import com.campus.workstudy.modules.stats.vo.EmployerStatsVO;
import com.campus.workstudy.modules.stats.vo.JobDistributionVO;
import com.campus.workstudy.modules.stats.vo.OverviewVO;
import com.campus.workstudy.modules.stats.vo.SalaryTrendVO;
import com.campus.workstudy.security.annotation.RequireRole;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "统计看板")
@RestController
@RequestMapping("/api/v1/stats")
@RequiredArgsConstructor
public class StatsController {

    private final StatsService statsService;

    @Operation(summary = "管理员总览统计")
    @RequireRole({"ADMIN"})
    @GetMapping("/overview")
    public Result<OverviewVO> overview() {
        return Result.ok(statsService.overview(UserContext.userId()));
    }

    @Operation(summary = "单位自身统计")
    @RequireRole({"EMPLOYER"})
    @GetMapping("/employer")
    public Result<EmployerStatsVO> employerStats() {
        return Result.ok(statsService.employerStats(UserContext.userId()));
    }

    @Operation(summary = "岗位分类分布")
    @RequireRole({"ADMIN", "EMPLOYER"})
    @GetMapping("/job-distribution")
    public Result<List<JobDistributionVO>> jobDistribution() {
        return Result.ok(statsService.jobDistribution(UserContext.userId(), UserContext.userType()));
    }

    @Operation(summary = "近N周工资发放趋势")
    @RequireRole({"ADMIN", "EMPLOYER"})
    @GetMapping("/salary-trend")
    public Result<List<SalaryTrendVO>> salaryTrend(@RequestParam(defaultValue = "8") int weeks) {
        return Result.ok(statsService.salaryTrend(UserContext.userId(), UserContext.userType(), weeks));
    }
}
