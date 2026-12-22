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
import com.campus.workstudy.security.TokenVersionStore;
import com.campus.workstudy.security.annotation.RequireRole;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/admin")
@RequireRole({"ADMIN"})
@RequiredArgsConstructor
public class AdminStudentController {

    /** 与 AuthServiceImpl 的 refresh 单槽 key 保持一致 */
    private static final String REFRESH_KEY_PREFIX = "auth:refresh:";

    private final StudentProfileMapper studentProfileMapper;
    private final UserMapper userMapper;
    private final WorkBlacklistMapper blacklistMapper;
    private final TokenVersionStore tokenVersionStore;
    private final RedisTemplate<String, Object> redisTemplate;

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
        // 状态筛选下推到查询，保证分页 total 与页内容一致（先取该状态的 userId 集合再分页）
        if (StringUtils.hasText(status)) {
            List<Long> userIds = userMapper.selectList(new LambdaQueryWrapper<User>()
                            .select(User::getId).eq(User::getStatus, status))
                    .stream().map(User::getId).toList();
            if (userIds.isEmpty()) {
                Page<Map<String, Object>> empty = new Page<>(page, size, 0);
                empty.setRecords(List.of());
                return Result.ok(empty);
            }
            wrapper.in(StudentProfile::getUserId, userIds);
        }
        Page<StudentProfile> paged = studentProfileMapper.selectPage(PageUtil.of(page, size), wrapper);
        // 使用 LinkedHashMap 并对可空字段兜底空串，避免 Map.of 遇 null 抛 NPE（学生手机号选填）
        List<Map<String, Object>> records = paged.getRecords().stream().map(sp -> {
            User u = userMapper.selectById(sp.getUserId());
            String userStatus = u == null ? "UNKNOWN" : u.getStatus();
            Map<String, Object> row = new LinkedHashMap<String, Object>();
            row.put("id", sp.getId());
            row.put("userId", sp.getUserId());
            row.put("studentNo", nullToEmpty(sp.getStudentNo()));
            row.put("name", nullToEmpty(sp.getName()));
            row.put("college", nullToEmpty(sp.getCollege()));
            row.put("major", nullToEmpty(sp.getMajor()));
            row.put("phone", nullToEmpty(sp.getPhone()));
            row.put("reputationScore", sp.getReputationScore());
            row.put("restrictionReason", nullToEmpty(sp.getRestrictionReason()));
            row.put("status", userStatus);
            return row;
        }).toList();
        Page<Map<String, Object>> voPage = new Page<>(paged.getCurrent(), paged.getSize(), paged.getTotal());
        voPage.setRecords(records);
        return Result.ok(voPage);
    }

    private static String nullToEmpty(String value) {
        return value == null ? "" : value;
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
        if (freeze) {
            // 冻结即吊销：自增 tokenVersion 使旧 access token 立即 401，并删除 refresh 单槽（与登出/改密一致）
            tokenVersionStore.increment(sp.getUserId());
            redisTemplate.delete(REFRESH_KEY_PREFIX + sp.getUserId());
        }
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
