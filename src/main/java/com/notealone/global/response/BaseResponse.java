package com.notealone.global.response;

import com.notealone.global.code.ErrorCode;
import com.notealone.global.code.SuccessCode;
import org.springframework.http.ResponseEntity;

public record BaseResponse<T>(boolean success, String code, String message, T data) {

    public static ResponseEntity<BaseResponse<Void>> success(SuccessCode successCode) {
        return success(successCode, null);
    }

    public static <T> ResponseEntity<BaseResponse<T>> success(SuccessCode successCode, T data) {
        return ResponseEntity.status(successCode.getHttpStatus())
                .body(
                        new BaseResponse<>(
                                true, successCode.getCode(), successCode.getMessage(), data));
    }

    // 실패 응답의 본문만 만든다. 컨트롤러에서 직접 쓰지 않고 BusinessException을 던진다.
    public static BaseResponse<Void> fail(ErrorCode errorCode) {
        return fail(errorCode, null);
    }

    public static <T> BaseResponse<T> fail(ErrorCode errorCode, T data) {
        return new BaseResponse<>(false, errorCode.getCode(), errorCode.getMessage(), data);
    }
}
