package com.notealone.global.code;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

// API 문서에 에러를 표시하는 도메인별 어노테이션에 붙인다. value()는 ErrorCode Enum 배열이어야 한다.
@Target(ElementType.ANNOTATION_TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface ErrorCodeDocs {}
