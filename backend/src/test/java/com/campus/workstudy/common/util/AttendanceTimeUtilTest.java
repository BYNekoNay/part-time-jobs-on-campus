package com.campus.workstudy.common.util;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AttendanceTimeUtilTest {

    @Test
    void normalWhenOnTime() {
        assertEquals("NORMAL", AttendanceTimeUtil.resolveStatus(
                "周一至周五 18:00-20:00",
                LocalDateTime.of(2026, 9, 1, 18, 0),
                LocalDateTime.of(2026, 9, 1, 20, 0)));
    }

    @Test
    void graceOneMinuteIsNormal() {
        assertEquals("NORMAL", AttendanceTimeUtil.resolveStatus(
                "18:00~20:00",
                LocalDateTime.of(2026, 9, 1, 18, 1),
                LocalDateTime.of(2026, 9, 1, 20, 0)));
    }

    @Test
    void lateWhenAfterGrace() {
        assertEquals("LATE", AttendanceTimeUtil.resolveStatus(
                "18:00-20:00",
                LocalDateTime.of(2026, 9, 1, 18, 2),
                LocalDateTime.of(2026, 9, 1, 20, 0)));
    }

    @Test
    void earlyLeaveWhenCheckoutBeforeEnd() {
        assertEquals("EARLY_LEAVE", AttendanceTimeUtil.resolveStatus(
                "18:00-20:00",
                LocalDateTime.of(2026, 9, 1, 17, 58),
                LocalDateTime.of(2026, 9, 1, 19, 59)));
    }

    @Test
    void supportsChineseColonAndMultipleSegments() {
        assertEquals("NORMAL", AttendanceTimeUtil.resolveStatus(
                "上午 8：00—12：00，下午 14：00—18：00",
                LocalDateTime.of(2026, 9, 1, 8, 0),
                LocalDateTime.of(2026, 9, 1, 18, 0)));
        assertEquals("EARLY_LEAVE", AttendanceTimeUtil.resolveStatus(
                "上午 8：00—12：00，下午 14：00—18：00",
                LocalDateTime.of(2026, 9, 1, 8, 0),
                LocalDateTime.of(2026, 9, 1, 17, 0)));
    }

    @Test
    void normalWhenDescriptionCannotBeParsed() {
        assertEquals("NORMAL", AttendanceTimeUtil.resolveStatus(
                "课余时间灵活安排",
                LocalDateTime.of(2026, 9, 1, 18, 2),
                LocalDateTime.of(2026, 9, 1, 19, 0)));
        assertEquals("NORMAL", AttendanceTimeUtil.resolveStatus(null,
                LocalDateTime.of(2026, 9, 1, 18, 2), null));
    }
}