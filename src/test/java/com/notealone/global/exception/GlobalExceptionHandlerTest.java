package com.notealone.global.exception;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.notealone.global.code.ErrorCode;
import com.notealone.global.code.SuccessCode;
import com.notealone.global.response.BaseResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@WebMvcTest(GlobalExceptionHandlerTest.TestController.class)
@Import(GlobalExceptionHandlerTest.TestController.class)
@ExtendWith(OutputCaptureExtension.class)
class GlobalExceptionHandlerTest {

    private static final String SECRET = "secret-diary";

    @Autowired private MockMvc mockMvc;

    @Test
    void 성공하면_성공_코드의_상태와_데이터를_응답한다() throws Exception {
        mockMvc.perform(
                        post("/test/body")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(body("a")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.code").value("201"))
                .andExpect(jsonPath("$.message").value("생성 성공"))
                .andExpect(jsonPath("$.data").value("a"));
    }

    @Test
    void 비즈니스_예외는_에러_코드의_상태와_메시지로_응답한다(CapturedOutput output) throws Exception {
        mockMvc.perform(get("/test/business"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("TEST_NOT_FOUND"))
                .andExpect(jsonPath("$.message").value("존재하지 않습니다."))
                .andExpect(jsonPath("$.data").isEmpty());

        assertThat(output).contains("TEST_NOT_FOUND").doesNotContain("\tat ");
    }

    @Test
    void 비즈니스_예외가_5xx면_원인까지_로그에_남긴다(CapturedOutput output) throws Exception {
        mockMvc.perform(get("/test/external"))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.code").value("TEST_EXTERNAL_FAILED"));

        assertThat(output).contains("Caused by: java.lang.IllegalStateException: timeout");
    }

    @Test
    void 요청_본문_검증에_실패하면_필드별_메시지를_응답한다() throws Exception {
        mockMvc.perform(
                        post("/test/body")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(body("")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.data.content").value("본문은 비어있을 수 없습니다."));
    }

    @Test
    void 요청_파라미터_검증에_실패하면_파라미터별_메시지를_응답한다() throws Exception {
        mockMvc.perform(
                        post("/test/param")
                                .param("count", "0")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(body("")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.data.count").value("1 이상이어야 합니다."))
                .andExpect(jsonPath("$.data.content").value("본문은 비어있을 수 없습니다."));
    }

    @Test
    void 잘못된_요청의_값은_응답과_로그에_남기지_않는다(CapturedOutput output) throws Exception {
        mockMvc.perform(
                        post("/test/body")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"content\":\"a\",\"count\":\"" + SECRET + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("잘못된 요청입니다."))
                .andExpect(jsonPath("$.data").isEmpty());
        mockMvc.perform(get("/test/number").param("count", SECRET))
                .andExpect(status().isBadRequest());

        assertThat(output)
                .contains("HttpMessageNotReadableException", "MethodArgumentTypeMismatchException")
                .doesNotContain(SECRET);
    }

    @Test
    void 없는_경로는_404로_응답한다() throws Exception {
        mockMvc.perform(get("/none"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("RESOURCE_NOT_FOUND"))
                .andExpect(jsonPath("$.message").value("요청한 경로를 찾을 수 없습니다."));
    }

    @Test
    void 지원하지_않는_메서드는_405와_Allow_헤더로_응답한다() throws Exception {
        mockMvc.perform(put("/test/business"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(header().string("Allow", "GET"))
                .andExpect(jsonPath("$.code").value("METHOD_NOT_ALLOWED"));
    }

    @Test
    void SSE_요청에서도_에러는_JSON으로_응답한다() throws Exception {
        mockMvc.perform(get("/test/sse").accept(MediaType.TEXT_EVENT_STREAM))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.code").value("TEST_NOT_FOUND"));
    }

    @Test
    void 예상하지_못한_예외는_500으로_응답하고_내용을_숨긴다(CapturedOutput output) throws Exception {
        mockMvc.perform(get("/test/unexpected"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").value("INTERNAL_ERROR"))
                .andExpect(jsonPath("$.message").value("서버 내부 오류입니다."));

        assertThat(output).contains("ERROR", "java.lang.IllegalStateException: bug");
    }

    private String body(String content) {
        return "{\"content\":\"" + content + "\"}";
    }

    @Getter
    @RequiredArgsConstructor
    enum TestErrorCode implements ErrorCode {
        TEST_NOT_FOUND("TEST_NOT_FOUND", HttpStatus.NOT_FOUND, "존재하지 않습니다."),
        TEST_EXTERNAL_FAILED("TEST_EXTERNAL_FAILED", HttpStatus.BAD_GATEWAY, "잠시 후 다시 시도해 주세요.");

        private final String code;
        private final HttpStatus httpStatus;
        private final String message;
    }

    @Getter
    @RequiredArgsConstructor
    enum TestSuccessCode implements SuccessCode {
        TEST_CREATED(HttpStatus.CREATED, "생성 성공");

        private final HttpStatus httpStatus;
        private final String message;
    }

    record TestRequest(@NotBlank(message = "본문은 비어있을 수 없습니다.") String content, Integer count) {}

    @RestController
    static class TestController {

        @PostMapping("/test/body")
        ResponseEntity<BaseResponse<String>> body(@RequestBody @Valid TestRequest request) {
            return BaseResponse.success(TestSuccessCode.TEST_CREATED, request.content());
        }

        @PostMapping("/test/param")
        ResponseEntity<BaseResponse<Void>> param(
                @RequestParam @Min(value = 1, message = "1 이상이어야 합니다.") int count,
                @RequestBody @Valid TestRequest request) {
            return BaseResponse.success(TestSuccessCode.TEST_CREATED);
        }

        @GetMapping("/test/number")
        ResponseEntity<BaseResponse<Void>> number(@RequestParam int count) {
            return BaseResponse.success(TestSuccessCode.TEST_CREATED);
        }

        @GetMapping("/test/business")
        void business() {
            throw new BusinessException(TestErrorCode.TEST_NOT_FOUND);
        }

        @GetMapping("/test/external")
        void external() {
            throw new BusinessException(
                    TestErrorCode.TEST_EXTERNAL_FAILED, new IllegalStateException("timeout"));
        }

        @GetMapping(value = "/test/sse", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
        SseEmitter sse() {
            throw new BusinessException(TestErrorCode.TEST_NOT_FOUND);
        }

        @GetMapping("/test/unexpected")
        void unexpected() {
            throw new IllegalStateException("bug");
        }
    }
}
