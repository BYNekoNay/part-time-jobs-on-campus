package com.campus.workstudy.modules.job.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.workstudy.common.context.UserContext;
import com.campus.workstudy.common.result.Result;
import com.campus.workstudy.modules.job.dto.JobAuditRequest;
import com.campus.workstudy.modules.job.dto.JobBatchAuditRequest;
import com.campus.workstudy.modules.job.dto.JobCreateRequest;
import com.campus.workstudy.modules.job.dto.JobFavoriteRequest;
import com.campus.workstudy.modules.job.dto.JobQueryRequest;
import com.campus.workstudy.modules.job.dto.JobUpdateRequest;
import com.campus.workstudy.modules.job.service.JobService;
import com.campus.workstudy.modules.job.vo.JobFavoriteVO;
import com.campus.workstudy.modules.job.vo.JobVO;
import com.campus.workstudy.security.annotation.RequireRole;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "岗位")
@RestController
@RequestMapping("/api/v1/jobs")
@RequiredArgsConstructor
public class JobController {

    private final JobService jobService;

    @Operation(summary = "岗位搜索")
    @GetMapping
    public Result<Page<JobVO>> search(JobQueryRequest request) {
        return Result.ok(jobService.search(UserContext.userId(), UserContext.userType(), request));
    }

    @Operation(summary = "岗位详情")
    @GetMapping("/{id}")
    public Result<JobVO> detail(@PathVariable Long id) {
        return Result.ok(jobService.detail(UserContext.userId(), UserContext.userType(), id));
    }

    @Operation(summary = "发布岗位")
    @RequireRole({"EMPLOYER"})
    @PostMapping
    public Result<Long> create(@Valid @RequestBody JobCreateRequest request) {
        return Result.ok(jobService.create(UserContext.userId(), request));
    }

    @Operation(summary = "修改岗位")
    @RequireRole({"EMPLOYER"})
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody JobUpdateRequest request) {
        jobService.update(UserContext.userId(), id, request);
        return Result.ok();
    }

    @Operation(summary = "下架岗位")
    @RequireRole({"EMPLOYER"})
    @PostMapping("/{id}/offline")
    public Result<Void> offline(@PathVariable Long id) {
        jobService.offline(UserContext.userId(), id);
        return Result.ok();
    }

    @Operation(summary = "删除岗位（仅待审核/已驳回/已下架且无在途报名）")
    @RequireRole({"EMPLOYER"})
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        jobService.delete(UserContext.userId(), id);
        return Result.ok();
    }

    @Operation(summary = "审核岗位")
    @RequireRole({"ADMIN"})
    @PostMapping("/{id}/audit")
    public Result<Void> audit(@PathVariable Long id, @Valid @RequestBody JobAuditRequest request) {
        request.setJobId(id);
        jobService.audit(UserContext.userId(), request);
        return Result.ok();
    }

    @Operation(summary = "批量审核岗位")
    @RequireRole({"ADMIN"})
    @PostMapping("/batch-audit")
    public Result<Integer> batchAudit(@Valid @RequestBody JobBatchAuditRequest request) {
        return Result.ok(jobService.batchAudit(UserContext.userId(), request));
    }

    @Operation(summary = "收藏岗位")
    @RequireRole({"STUDENT"})
    @PostMapping("/favorites")
    public Result<Void> favorite(@Valid @RequestBody JobFavoriteRequest request) {
        jobService.favorite(UserContext.userId(), request);
        return Result.ok();
    }

    @Operation(summary = "我的收藏")
    @RequireRole({"STUDENT"})
    @GetMapping("/favorites/my")
    public Result<Page<JobFavoriteVO>> myFavorites(@RequestParam(defaultValue = "1") Long page,
                                                   @RequestParam(defaultValue = "10") Long size) {
        return Result.ok(jobService.myFavorites(UserContext.userId(), page, size));
    }

    @Operation(summary = "取消收藏")
    @RequireRole({"STUDENT"})
    @DeleteMapping("/favorites/{id}")
    public Result<Void> unfavorite(@PathVariable Long id) {
        jobService.unfavorite(UserContext.userId(), id);
        return Result.ok();
    }

    @Operation(summary = "按岗位取消收藏")
    @RequireRole({"STUDENT"})
    @DeleteMapping("/favorites/job/{jobId}")
    public Result<Void> unfavoriteByJob(@PathVariable Long jobId) {
        jobService.unfavoriteByJob(UserContext.userId(), jobId);
        return Result.ok();
    }
}
