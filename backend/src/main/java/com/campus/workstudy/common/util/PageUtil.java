package com.campus.workstudy.common.util;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

/** 统一分页参数归一化：页码最小 1，每页条数 1~100，防止 size=-1 等绕过上限。 */
public final class PageUtil {

    public static final long MAX_SIZE = 100L;

    private PageUtil() {
    }

    public static <T> Page<T> of(Number page, Number size) {
        long p = page == null ? 1L : page.longValue();
        long s = size == null ? 10L : size.longValue();
        if (p < 1) {
            p = 1L;
        }
        if (s < 1) {
            s = 10L;
        }
        if (s > MAX_SIZE) {
            s = MAX_SIZE;
        }
        return new Page<>(p, s);
    }
}
