package com.campus.workstudy.modules.attendance.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.workstudy.modules.attendance.dto.AttendanceCorrectRequest;
import com.campus.workstudy.modules.attendance.dto.AttendanceManualRequest;
import com.campus.workstudy.modules.attendance.dto.CheckInRequest;
import com.campus.workstudy.modules.attendance.dto.CheckOutRequest;
import com.campus.workstudy.modules.attendance.vo.AttendanceVO;
import com.campus.workstudy.modules.attendance.vo.TodayAttendanceVO;

import java.time.LocalDate;
import java.util.List;

public interface AttendanceService {

    Long checkIn(Long userId, CheckInRequest request);

    void checkOut(Long userId, CheckOutRequest request);

    Page<AttendanceVO> page(Long userId, String userType, Long employmentId, String status,
                            LocalDate startDate, LocalDate endDate, Long page, Long size);

    List<TodayAttendanceVO> today(Long userId);

    void correct(Long userId, Long attendanceId, AttendanceCorrectRequest request);

    Long manual(Long userId, AttendanceManualRequest request);
}