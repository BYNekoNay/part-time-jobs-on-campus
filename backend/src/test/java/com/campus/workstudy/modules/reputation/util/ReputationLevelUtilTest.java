package com.campus.workstudy.modules.reputation.util;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ReputationLevelUtilTest {

    @Test
    void levelBoundaries() {
        assertEquals("S", ReputationLevelUtil.levelOf(new BigDecimal("100")));
        assertEquals("S", ReputationLevelUtil.levelOf(new BigDecimal("95")));
        assertEquals("A", ReputationLevelUtil.levelOf(new BigDecimal("94.99")));
        assertEquals("A", ReputationLevelUtil.levelOf(new BigDecimal("85")));
        assertEquals("B", ReputationLevelUtil.levelOf(new BigDecimal("84.99")));
        assertEquals("B", ReputationLevelUtil.levelOf(new BigDecimal("70")));
        assertEquals("C", ReputationLevelUtil.levelOf(new BigDecimal("69.99")));
        assertEquals("C", ReputationLevelUtil.levelOf(null));
    }
}