package com.campus.workstudy.modules.reputation.util;

import java.math.BigDecimal;

/**
 * 信誉等级规则（毕业设计口径）：S ≥ 95，A ≥ 85，B ≥ 70，其余 C。
 * 信誉分变动后自动重算并回写单位档案，用于保证金比例配置。
 */
public final class ReputationLevelUtil {

    private static final BigDecimal LEVEL_S = new BigDecimal("95");
    private static final BigDecimal LEVEL_A = new BigDecimal("85");
    private static final BigDecimal LEVEL_B = new BigDecimal("70");

    private ReputationLevelUtil() {
    }

    public static String levelOf(BigDecimal score) {
        if (score == null) {
            return "C";
        }
        if (score.compareTo(LEVEL_S) >= 0) {
            return "S";
        }
        if (score.compareTo(LEVEL_A) >= 0) {
            return "A";
        }
        if (score.compareTo(LEVEL_B) >= 0) {
            return "B";
        }
        return "C";
    }
}