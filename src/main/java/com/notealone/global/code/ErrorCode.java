package com.notealone.global.code;

import org.springframework.http.HttpStatus;

public interface ErrorCode {

    // 앱이 에러를 구분하는 값이다. 한번 앱에 나간 값은 바꾸거나 다른 뜻으로 다시 쓰지 않는다.
    String getCode();

    HttpStatus getHttpStatus();

    String getMessage();
}
