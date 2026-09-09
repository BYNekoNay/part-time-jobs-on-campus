package com.campus.workstudy.common.exception;

import com.campus.workstudy.common.result.ResultCode;
import lombok.Getter;

@Getter
public class BizException extends RuntimeException {

    private final int code;
    private final int httpStatus;

    public BizException(ResultCode resultCode) {
        this(resultCode, resultCode.getMessage(), 200);
    }

    public BizException(ResultCode resultCode, String message) {
        this(resultCode, message, 200);
    }

    public BizException(ResultCode resultCode, String message, int httpStatus) {
        super(message);
        this.code = resultCode.getCode();
        this.httpStatus = httpStatus;
    }

    public BizException(int code, String message) {
        super(message);
        this.code = code;
        this.httpStatus = 200;
    }
}
