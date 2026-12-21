package com.campus.workstudy.modules.notice.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.workstudy.common.context.UserContext;
import com.campus.workstudy.common.result.Result;
import com.campus.workstudy.modules.notice.dto.NoticeCreateRequest;
import com.campus.workstudy.modules.notice.dto.NoticeUpdateRequest;
import com.campus.workstudy.modules.notice.service.NoticeService;
import com.campus.workstudy.modules.notice.vo.NoticeVO;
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

@Tag(name = "公告")
@RestController
@RequestMapping("/api/v1/notices")
@RequiredArgsConstructor
public class NoticeController {

    private final NoticeService noticeService;

    @Operation(summary = "公告列表（已发布，按范围）")
    @GetMapping
    public Result<Page<NoticeVO>> page(@RequestParam(required = false) String status,
                                      @RequestParam(defaultValue = "1") Long page,
                                       @RequestParam(defaultValue = "10") Long size) {
        if ("ADMIN".equals(UserContext.userType())) {
            return Result.ok(noticeService.pageForAdmin(status, page, size));
        }
        return Result.ok(noticeService.page(UserContext.userType(), page, size));
    }

    @Operation(summary = "发布公告")
    @RequireRole({"ADMIN"})
    @PostMapping
    public Result<Long> create(@Valid @RequestBody NoticeCreateRequest request) {
        return Result.ok(noticeService.create(UserContext.userId(), request));
    }

    @Operation(summary = "编辑/上架/下架公告")
    @RequireRole({"ADMIN"})
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody NoticeUpdateRequest request) {
        noticeService.update(UserContext.userId(), id, request);
        return Result.ok();
    }
}

