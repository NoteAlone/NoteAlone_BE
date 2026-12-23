package com.notealone.global.exception;

import com.notealone.global.code.ErrorCode;
import com.notealone.global.code.GlobalErrorCode;
import com.notealone.global.response.BaseResponse;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<Object> handleBusinessException(BusinessException e, WebRequest request) {
        ErrorCode errorCode = e.getErrorCode();
        return respond(e, BaseResponse.fail(errorCode), errorCode.getHttpStatus(), request);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Object> handleUnexpectedException(Exception e, WebRequest request) {
        ErrorCode errorCode = GlobalErrorCode.INTERNAL_ERROR;
        return respond(e, BaseResponse.fail(errorCode), errorCode.getHttpStatus(), request);
    }

    // @RequestBody 검증 실패
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException e,
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request) {
        Map<String, String> errors = new LinkedHashMap<>();
        addErrors(errors, e.getBindingResult().getAllErrors(), e.getObjectName());
        return handleExceptionInternal(
                e,
                BaseResponse.fail(GlobalErrorCode.INVALID_REQUEST, errors),
                headers,
                status,
                request);
    }

    // @RequestParam, @PathVariable 검증 실패. 이런 검증이 있는 메서드에서는 @RequestBody 검증 실패도 여기로 온다.
    @Override
    protected ResponseEntity<Object> handleHandlerMethodValidationException(
            HandlerMethodValidationException e,
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request) {
        if (e.isForReturnValue()) {
            return handleExceptionInternal(e, null, headers, status, request);
        }
        Map<String, String> errors = new LinkedHashMap<>();
        e.getParameterValidationResults()
                .forEach(result ->
                        addErrors(
                                errors,
                                result.getResolvableErrors(),
                                result.getMethodParameter().getParameterName()));
        return handleExceptionInternal(
                e,
                BaseResponse.fail(GlobalErrorCode.INVALID_REQUEST, errors),
                headers,
                status,
                request);
    }

    // 모든 예외가 거치는 곳. Spring MVC 표준 예외는 body 없이 들어온다.
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception e,
            Object body,
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request) {
        writeLog(e, status, request);

        HttpHeaders jsonHeaders = new HttpHeaders();
        jsonHeaders.putAll(headers);
        // 형식을 정해 두지 않으면 SSE 요청(Accept: text/event-stream)에서 에러 응답을 보내지 못한다.
        jsonHeaders.setContentType(MediaType.APPLICATION_JSON);

        Object responseBody =
                body instanceof BaseResponse<?>
                        ? body
                        : BaseResponse.fail(GlobalErrorCode.from(status));
        return super.handleExceptionInternal(e, responseBody, jsonHeaders, status, request);
    }

    private ResponseEntity<Object> respond(
            Exception e, BaseResponse<?> body, HttpStatusCode status, WebRequest request) {
        return handleExceptionInternal(e, body, new HttpHeaders(), status, request);
    }

    private void addErrors(
            Map<String, String> errors,
            List<? extends MessageSourceResolvable> validationErrors,
            String defaultName) {
        for (MessageSourceResolvable error : validationErrors) {
            String name =
                    error instanceof FieldError fieldError ? fieldError.getField() : defaultName;
            errors.putIfAbsent(name, error.getDefaultMessage());
        }
    }

    // 4xx 예외의 메시지에는 사용자가 보낸 값이 들어 있을 수 있어 예외 종류만 남긴다.
    private void writeLog(Exception e, HttpStatusCode status, WebRequest request) {
        String path = request.getDescription(false);
        if (status.is5xxServerError()) {
            log.error("[{}] {}", status.value(), path, e);
            return;
        }
        String reason =
                e instanceof BusinessException businessException
                        ? businessException.getErrorCode().getCode()
                        : e.getClass().getSimpleName();
        log.warn("[{}] {} {}", status.value(), path, reason);
    }
}
