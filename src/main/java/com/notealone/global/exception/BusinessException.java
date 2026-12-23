package com.notealone.global.exception;

import com.notealone.global.code.ErrorCode;
import lombok.Getter;

@Getter
public class BusinessException extends RuntimeException {

    private final ErrorCode errorCode;

    public BusinessException(ErrorCode errorCode) {
        this(errorCode, null);
    }

    // 다른 예외를 바꿔 던질 때 쓴다. cause를 넘겨야 로그에 진짜 원인이 남는다.
    public BusinessException(ErrorCode errorCode, Throwable cause) {
        super(errorCode.getMessage(), cause);
        this.errorCode = errorCode;
    }
}
