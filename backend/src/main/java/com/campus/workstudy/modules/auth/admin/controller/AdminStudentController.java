package com.campus.workstudy.modules.auth.admin.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.workstudy.common.result.Result;
import com.campus.workstudy.common.util.PageUtil;
import com.campus.workstudy.modules.auth.entity.StudentProfile;
import com.campus.workstudy.modules.auth.entity.User;
import com.campus.workstudy.modules.auth.mapper.StudentProfileMapper;
import com.campus.workstudy.modules.auth.mapper.UserMapper;
import com.campus.workstudy.modules.reputation.entity.WorkBlacklist;
import com.campus.workstudy.modules.reputation.mapper.WorkBlacklistMapper;
import com.campus.workstudy.security.annotation.RequireRole;
import lombok.RequiredArgsConstructor;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/admin")
@RequireRole({"ADMIN"})
@RequiredArgsConstructor
public class AdminStudentController {

    private final StudentProfileMapper studentProfileMapper;
    private final UserMapper userMapper;
    private final WorkBlacklistMapper blacklistMapper;

    @GetMapping("/students")
    public Result<Page<Map<String, Object>>> students(@RequestParam(required = false) String keyword,
                                                      @RequestParam(required = false) String status,
                                                      @RequestParam(defaultValue = "1") Long page,
                                                      @RequestParam(defaultValue = "10") Long size) {
        LambdaQueryWrapper<StudentProfile> wrapper = Wrappers.<StudentProfile>lambdaQuery()
                .and(StringUtils.hasText(keyword), w -> w.like(StudentProfile::getName, keyword)
                        .or().like(StudentProfile::getStudentNo, keyword)
                        .or().like(StudentProfile::getCollege, keyword))
                .orderByDesc(StudentProfile::getId);
        Page<StudentProfile> paged = studentProfileMapper.selectPage(PageUtil.of(page, size), wrapper);
        List<Map<String, Object>> records = paged.getRecords().stream().map(sp -> {
            User u = userMapper.selectById(sp.getUserId());
            String userStatus = u == null ? "UNKNOWN" : u.getStatus();
            if (StringUtils.hasText(status) && !status.equals(userStatus)) {
                return null;
            }
            return Map.<String, Object>of(
                    "id", sp.getId(), "userId", sp.getUserId(), "studentNo", sp.getStudentNo(),
                    "name", sp.getName(), "college", sp.getCollege(), "major", sp.getMajor(),
                    "phone", sp.getPhone(), "reputationScore", sp.getReputationScore(),
                    "restrictionReason", sp.getRestrictionReason() == null ? "" : sp.getRestrictionReason(),
                    "status", userStatus);
        }).filter(java.util.Objects::nonNull).toList();
        Page<Map<String, Object>> voPage = new Page<>(paged.getCurrent(), paged.getSize(), paged.getTotal());
        voPage.setRecords(records);
        return Result.ok(voPage);
    }

    @PutMapping("/students/{id}")
    public Result<Void> update(@PathVariable Long id, @RequestBody Map<String, String> body) {
        StudentProfile sp = studentProfileMapper.selectById(id);
        if (sp == null) {
            return Result.fail(com.campus.workstudy.common.result.ResultCode.NOT_FOUND, "学生不存在");
        }
        var sw = new LambdaUpdateWrapper<StudentProfile>().eq(StudentProfile::getId, id);
        if (body.containsKey("name")) sw.set(StudentProfile::getName, body.get("name"));
        if (body.containsKey("college")) sw.set(StudentProfile::getCollege, body.get("college"));
        if (body.containsKey("major")) sw.set(StudentProfile::getMajor, body.get("major"));
        if (body.containsKey("phone")) sw.set(StudentProfile::getPhone, body.get("phone"));
        if (body.containsKey("restrictionReason")) sw.set(StudentProfile::getRestrictionReason, body.get("restrictionReason"));
        studentProfileMapper.update(null, sw);
        if (body.containsKey("phone")) {
            userMapper.update(null, new LambdaUpdateWrapper<User>().eq(User::getId, sp.getUserId()).set(User::getPhone, body.get("phone")));
        }
        return Result.ok();
    }

    @PostMapping("/students/{id}/freeze")
    public Result<Void> freeze(@PathVariable Long id, @RequestParam boolean freeze) {
        StudentProfile sp = studentProfileMapper.selectById(id);
        if (sp == null) {
            return Result.fail(com.campus.workstudy.common.result.ResultCode.NOT_FOUND, "学生不存在");
        }
        userMapper.update(null, new LambdaUpdateWrapper<User>()
                .eq(User::getId, sp.getUserId())
                .set(User::getStatus, freeze ? "FROZEN" : "ACTIVE"));
        return Result.ok();
    }

    @GetMapping("/blacklist")
    public Result<Page<WorkBlacklist>> blacklist(@RequestParam(required = false) String status,
                                                 @RequestParam(defaultValue = "1") Long page,
                                                 @RequestParam(defaultValue = "10") Long size) {
        return Result.ok(blacklistMapper.selectPage(PageUtil.of(page, size),
                Wrappers.<WorkBlacklist>lambdaQuery()
                        .eq(StringUtils.hasText(status), WorkBlacklist::getStatus, status)
                        .orderByDesc(WorkBlacklist::getId)));
    }

    @PostMapping("/blacklist")
    public Result<Long> addBlacklist(@RequestBody Map<String, Object> body) {
        WorkBlacklist b = new WorkBlacklist();
        b.setTargetType(String.valueOf(body.getOrDefault("targetType", "STUDENT")));
        b.setTargetId(Long.valueOf(String.valueOf(body.get("targetId"))));
        b.setLimitType(String.valueOf(body.getOrDefault("limitType", "FULL_BLACKLIST")));
        b.setReason(String.valueOf(body.getOrDefault("reason", "管理员限制")));
        b.setStatus("ACTIVE");
        if (body.get("releaseTime") != null && StringUtils.hasText(String.valueOf(body.get("releaseTime")))) {
            b.setReleaseTime(LocalDateTime.parse(String.valueOf(body.get("releaseTime"))));
        }
        blacklistMapper.insert(b);
        return Result.ok(b.getId());
    }

    @PostMapping("/blacklist/{id}/release")
    public Result<Void> release(@PathVariable Long id) {
        WorkBlacklist b = blacklistMapper.selectById(id);
        if (b != null) {
            blacklistMapper.update(null, new LambdaUpdateWrapper<WorkBlacklist>()
                    .eq(WorkBlacklist::getId, id)
                    .set(WorkBlacklist::getStatus, "RELEASED")
                    .set(WorkBlacklist::getReleaseTime, LocalDateTime.now()));
        }
        return Result.ok();
    }
}
