package com.notealone.global.config;

import com.notealone.global.code.ErrorCode;
import com.notealone.global.code.ErrorCodeDocs;
import com.notealone.global.code.GlobalErrorCode;
import com.notealone.global.response.BaseResponse;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.examples.Example;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.responses.ApiResponse;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.customizers.OperationCustomizer;
import org.springframework.core.annotation.AnnotationUtils;
import org.springframework.core.annotation.MergedAnnotations;
import org.springframework.core.annotation.MergedAnnotations.SearchStrategy;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import tools.jackson.databind.json.JsonMapper;

// API 문서의 실패 응답을 ErrorCode Enum에서 만든다. 같은 상태 코드를 @ApiResponse로 직접 적어도 Enum의 내용이 우선한다.
@Component
@RequiredArgsConstructor
public class ErrorResponseCustomizer implements OperationCustomizer {

    private final JsonMapper jsonMapper;

    @Override
    public Operation customize(Operation operation, HandlerMethod handlerMethod) {
        List<ErrorCode> errorCodes = new ArrayList<>();
        if (operation.getParameters() != null || operation.getRequestBody() != null) {
            errorCodes.add(GlobalErrorCode.INVALID_REQUEST);
        }
        errorCodes.addAll(findDocumentedErrorCodes(handlerMethod.getMethod()));
        errorCodes.add(GlobalErrorCode.INTERNAL_ERROR);

        Map<HttpStatus, List<ErrorCode>> errorCodesByStatus =
                errorCodes.stream()
                        .collect(
                                Collectors.groupingBy(
                                        ErrorCode::getHttpStatus,
                                        TreeMap::new,
                                        Collectors.toList()));
        errorCodesByStatus.forEach((status, codes) ->
                operation
                        .getResponses()
                        .put(String.valueOf(status.value()), createResponse(codes)));
        return operation;
    }

    // 컨트롤러가 구현한 인터페이스의 메서드에 붙은 어노테이션도 찾는다.
    private List<ErrorCode> findDocumentedErrorCodes(Method method) {
        return MergedAnnotations.from(method, SearchStrategy.TYPE_HIERARCHY).stream()
                .filter(annotation -> annotation.getType().isAnnotationPresent(ErrorCodeDocs.class))
                .flatMap(annotation ->
                        toErrorCodes(AnnotationUtils.getValue(annotation.synthesize())))
                .distinct()
                .toList();
    }

    private Stream<ErrorCode> toErrorCodes(Object value) {
        return Arrays.stream((ErrorCode[]) value);
    }

    private ApiResponse createResponse(List<ErrorCode> errorCodes) {
        MediaType body = new MediaType();
        errorCodes.forEach(
                errorCode -> body.addExamples(errorCode.getCode(), createExample(errorCode)));

        String description =
                errorCodes.stream().map(ErrorCode::getMessage).collect(Collectors.joining(" / "));
        return new ApiResponse()
                .description(description)
                .content(new Content().addMediaType("application/json", body));
    }

    // 앱에 보내는 응답과 같은 설정(jsonMapper)으로 바꿔 예시가 실제 응답과 같게 한다.
    private Example createExample(ErrorCode errorCode) {
        Object data =
                errorCode == GlobalErrorCode.INVALID_REQUEST ? Map.of("필드 이름", "검증 실패 메시지") : null;
        return new Example()
                .summary(errorCode.getMessage())
                .value(jsonMapper.valueToTree(BaseResponse.fail(errorCode, data)));
    }
}
