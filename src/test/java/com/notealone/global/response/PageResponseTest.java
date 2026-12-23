package com.notealone.global.response;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

class PageResponseTest {

    @Test
    void 페이지_번호는_1부터_시작한다() {
        PageResponse<String> response =
                PageResponse.from(new PageImpl<>(List.of("a", "b"), PageRequest.of(0, 2), 3));

        assertThat(response).isEqualTo(new PageResponse<>(List.of("a", "b"), 1, 2, 3, 2, true));
    }
}
