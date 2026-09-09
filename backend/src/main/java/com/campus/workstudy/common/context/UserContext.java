package com.campus.workstudy.common.context;

import lombok.AllArgsConstructor;
import lombok.Data;

public final class UserContext {

    private static final ThreadLocal<LoginUser> HOLDER = new ThreadLocal<>();

    private UserContext() {
    }

    public static void set(LoginUser user) {
        HOLDER.set(user);
    }

    public static LoginUser get() {
        return HOLDER.get();
    }

    public static Long userId() {
        LoginUser user = HOLDER.get();
        return user == null ? null : user.getUserId();
    }

    public static String userType() {
        LoginUser user = HOLDER.get();
        return user == null ? null : user.getUserType();
    }

    public static void clear() {
        HOLDER.remove();
    }

    @Data
    @AllArgsConstructor
    public static class LoginUser {
        private Long userId;
        private String userType;
        private String username;
    }
}
