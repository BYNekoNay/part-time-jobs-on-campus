package com.campus.workstudy.common.util;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 考勤状态判定工具：从岗位工作时间的自由文本描述中提取首尾时段，
 * 按「上班后宽限 1 分钟」和「下班前签退」规则判定迟到 / 早退。
 */
public final class AttendanceTimeUtil {

    private static final Pattern TIME_PATTERN = Pattern.compile("(\\d{1,2})[:：](\\d{2})");
    private static final long LATE_GRACE_MINUTES = 1L;

    private AttendanceTimeUtil() {
    }

    public static String resolveStatus(String workTimeDesc, LocalDateTime checkIn, LocalDateTime checkOut) {
        if (checkIn == null || workTimeDesc == null || workTimeDesc.isBlank()) {
            return "NORMAL";
        }
        List<int[]> times = parseTimes(workTimeDesc);
        if (times.size() < 2) {
            return "NORMAL";
        }
        LocalDate date = checkIn.toLocalDate();
        LocalDateTime expectStart = date.atTime(times.get(0)[0], times.get(0)[1]);
        LocalDateTime expectEnd = date.atTime(times.get(times.size() - 1)[0], times.get(times.size() - 1)[1]);
        if (expectEnd.isBefore(expectStart)) {
            expectEnd = expectEnd.plusDays(1);
        }
        if (checkIn.isAfter(expectStart.plusMinutes(LATE_GRACE_MINUTES))) {
            return "LATE";
        }
        if (checkOut != null && checkOut.isBefore(expectEnd)) {
            return "EARLY_LEAVE";
        }
        return "NORMAL";
    }

    private static List<int[]> parseTimes(String text) {
        List<int[]> times = new ArrayList<>();
        Matcher matcher = TIME_PATTERN.matcher(text);
        while (matcher.find()) {
            int hour = Integer.parseInt(matcher.group(1));
            int minute = Integer.parseInt(matcher.group(2));
            if (hour >= 0 && hour <= 23 && minute >= 0 && minute <= 59) {
                times.add(new int[]{hour, minute});
            }
        }
        return times;
    }
}