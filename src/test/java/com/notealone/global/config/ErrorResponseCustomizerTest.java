package com.notealone.global.config;

import static org.hamcrest.Matchers.aMapWithSize;
import static org.hamcrest.Matchers.hasEntry;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.notealone.TestcontainersConfiguration;
import com.notealone.global.code.ErrorCode;
import com.notealone.global.code.ErrorCodeDocs;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, ErrorResponseCustomizerTest.TestController.class})
class ErrorResponseCustomizerTest {

    @Autowired private MockMvc mockMvc;

    @Test
    void 공통_실패_응답은_적지_않아도_문서에_나온다() throws Exception {
        getDocs()
                .andExpect(jsonPath(responses("/test/docs/common")).value(aMapWithSize(3)))
                .andExpect(jsonPath(responses("/test/docs/common") + "['200']").exists())
                .andExpect(
                        jsonPath(example("/test/docs/common", 400, "INVALID_REQUEST") + ".data")
                                .isNotEmpty())
                .andExpect(
                        jsonPath(example("/test/docs/common", 500, "INTERNAL_ERROR") + ".code")
                                .value("INTERNAL_ERROR"));
    }

    @Test
    void 인터페이스에_적은_에러는_Enum의_상태와_메시지로_문서에_나온다() throws Exception {
        String notFound = example("/test/docs", 404, "DOCS_NOT_FOUND");

        getDocs()
                .andExpect(
                        jsonPath(responses("/test/docs") + "['404'].description")
                                .value("문서가 없습니다."))
                .andExpect(jsonPath(notFound + ".success").value(false))
                .andExpect(jsonPath(notFound + ".code").value("DOCS_NOT_FOUND"))
                .andExpect(jsonPath(notFound + ".message").value("문서가 없습니다."))
                .andExpect(jsonPath(notFound).value(hasEntry(is("data"), nullValue())));
    }

    @Test
    void 상태_코드가_같은_에러는_한_응답에_예시로_모인다() throws Exception {
        getDocs()
                .andExpect(jsonPath(example("/test/docs", 400, "INVALID_REQUEST")).exists())
                .andExpect(jsonPath(example("/test/docs", 400, "DOCS_TOO_LONG")).exists());
    }

    @Test
    void 같은_상태_코드를_직접_적어도_Enum의_내용이_우선한다() throws Exception {
        getDocs()
                .andExpect(
                        jsonPath(responses("/test/docs/custom") + "['404'].description")
                                .value("문서가 없습니다."));
    }

    private ResultActions getDocs() throws Exception {
        return mockMvc.perform(get("/v3/api-docs")).andExpect(status().isOk());
    }

    private String responses(String path) {
        return "$.paths['" + path + "'].get.responses";
    }

    private String example(String path, int status, String code) {
        return responses(path)
                + "['%d'].content['application/json'].examples.%s.value".formatted(status, code);
    }

    @Getter
    @RequiredArgsConstructor
    enum DocsErrorCode implements ErrorCode {
        DOCS_NOT_FOUND("DOCS_NOT_FOUND", HttpStatus.NOT_FOUND, "문서가 없습니다."),
        DOCS_TOO_LONG("DOCS_TOO_LONG", HttpStatus.BAD_REQUEST, "문서가 너무 깁니다.");

        private final String code;
        private final HttpStatus httpStatus;
        private final String message;
    }

    @ErrorCodeDocs
    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @interface DocsErrors {
        DocsErrorCode[] value();
    }

    interface TestApi {

        @DocsErrors({DocsErrorCode.DOCS_NOT_FOUND, DocsErrorCode.DOCS_TOO_LONG})
        @GetMapping("/test/docs")
        String docs(@RequestParam int count);
    }

    @RestController
    static class TestController implements TestApi {

        @Override
        public String docs(int count) {
            return "ok";
        }

        @GetMapping("/test/docs/common")
        String common(@RequestParam int count) {
            return "ok";
        }

        @GetMapping("/test/docs/custom")
        @ApiResponse(responseCode = "404", description = "직접 적은 설명")
        @DocsErrors(DocsErrorCode.DOCS_NOT_FOUND)
        String custom(@RequestParam int count) {
            return "ok";
        }
    }
}
