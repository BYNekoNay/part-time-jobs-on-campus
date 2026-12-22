package com.campus.workstudy.modules.attendance.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.workstudy.common.context.UserContext;
import com.campus.workstudy.common.result.Result;
import com.campus.workstudy.modules.attendance.dto.AttendanceCorrectRequest;
import com.campus.workstudy.modules.attendance.dto.AttendanceManualRequest;
import com.campus.workstudy.modules.attendance.dto.CheckInRequest;
import com.campus.workstudy.modules.attendance.dto.CheckOutRequest;
import com.campus.workstudy.modules.attendance.service.AttendanceService;
import com.campus.workstudy.modules.attendance.vo.AttendanceVO;
import com.campus.workstudy.modules.attendance.vo.TodayAttendanceVO;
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
import java.util.List;

@Tag(name = "考勤")
@RestController
@RequestMapping("/api/v1/attendances")
@RequiredArgsConstructor
public class AttendanceController {

    private final AttendanceService attendanceService;

    @Operation(summary = "学生签到")
    @RequireRole({"STUDENT"})
    @PostMapping("/check-in")
    public Result<Long> checkIn(@Valid @RequestBody CheckInRequest request) {
        return Result.ok(attendanceService.checkIn(UserContext.userId(), request));
    }

    @Operation(summary = "学生签退")
    @RequireRole({"STUDENT"})
    @PostMapping("/check-out")
    public Result<Void> checkOut(@Valid @RequestBody CheckOutRequest request) {
        attendanceService.checkOut(UserContext.userId(), request);
        return Result.ok();
    }

    @Operation(summary = "考勤列表")
    @GetMapping
    public Result<Page<AttendanceVO>> page(@RequestParam(required = false) Long employmentId,
                                           @RequestParam(required = false) String status,
                                           @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
                                           @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
                                           @RequestParam(defaultValue = "1") Long page,
                                           @RequestParam(defaultValue = "10") Long size) {
        return Result.ok(attendanceService.page(UserContext.userId(), UserContext.userType(),
                employmentId, status, startDate, endDate, page, size));
    }

    @Operation(summary = "今日考勤面板（学生）")
    @RequireRole({"STUDENT"})
    @GetMapping("/today")
    public Result<List<TodayAttendanceVO>> today() {
        return Result.ok(attendanceService.today(UserContext.userId()));
    }

    @Operation(summary = "单位补录考勤")
    @RequireRole({"EMPLOYER"})
    @PostMapping("/manual")
    public Result<Long> manual(@Valid @RequestBody AttendanceManualRequest request) {
        return Result.ok(attendanceService.manual(UserContext.userId(), request));
    }

    @Operation(summary = "单位修正异常考勤")
    @RequireRole({"EMPLOYER"})
    @PostMapping("/{id}/correct")
    public Result<Void> correct(@PathVariable Long id, @Valid @RequestBody AttendanceCorrectRequest request) {
        attendanceService.correct(UserContext.userId(), id, request);
        return Result.ok();
    }
}