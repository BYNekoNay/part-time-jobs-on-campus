package com.campus.workstudy.modules.job.controller;

import com.campus.workstudy.common.context.UserContext;
import com.campus.workstudy.common.result.Result;
import com.campus.workstudy.modules.job.dto.JobCategoryRequest;
import com.campus.workstudy.modules.job.service.JobCategoryService;
import com.campus.workstudy.modules.job.vo.JobCategoryVO;
import com.campus.workstudy.security.annotation.RequireRole;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "岗位分类")
@RestController
@RequestMapping("/api/v1/jobs/categories")
@RequiredArgsConstructor
public class JobCategoryController {

    private final JobCategoryService jobCategoryService;

    @Operation(summary = "岗位分类列表")
    @GetMapping
    public Result<List<JobCategoryVO>> list() {
        return Result.ok(jobCategoryService.listAll());
    }

    @Operation(summary = "新增岗位分类")
    @RequireRole({"ADMIN"})
    @PostMapping
    public Result<JobCategoryVO> create(@Valid @RequestBody JobCategoryRequest request) {
        return Result.ok(jobCategoryService.create(UserContext.userId(), request));
    }

    @Operation(summary = "删除岗位分类")
    @RequireRole({"ADMIN"})
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        jobCategoryService.delete(UserContext.userId(), id);
        return Result.ok();
    }
}

