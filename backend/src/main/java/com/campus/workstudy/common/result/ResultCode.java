package com.campus.workstudy.common.result;

import lombok.Getter;

@Getter
public enum ResultCode {

    SUCCESS(0, "成功"),

    BAD_REQUEST(10000, "参数校验失败"),
    UNAUTHORIZED(10001, "未登录或登录已过期"),
    FORBIDDEN(10002, "无权限访问"),
    BAD_CREDENTIALS(10003, "账号或密码错误"),
    ACCOUNT_FROZEN(10004, "账号已冻结，请联系管理员"),
    TOKEN_INVALID(10005, "令牌无效或已过期"),

    BIZ_ERROR(20000, "业务处理失败"),
    DATA_CONFLICT(20001, "数据冲突或重复操作"),
    ILLEGAL_STATE(50002, "非法状态流转"),
    NOT_FOUND(20004, "数据不存在"),

    SYSTEM_ERROR(50000, "系统异常，请稍后重试");

    private final int code;
    private final String message;

    ResultCode(int code, String message) {
        this.code = code;
        this.message = message;
    }
}
