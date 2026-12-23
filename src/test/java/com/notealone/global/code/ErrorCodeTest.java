package com.notealone.global.code;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.core.type.filter.AssignableTypeFilter;
import org.springframework.util.ClassUtils;

class ErrorCodeTest {

    @Test
    void 에러_코드_값은_모든_도메인에서_겹치지_않는다() {
        List<ErrorCode> errorCodes = findAllErrorCodes();

        assertThat(errorCodes).contains(GlobalErrorCode.values());
        assertThat(errorCodes).extracting(ErrorCode::getCode).doesNotHaveDuplicates();
    }

    // com.notealone 아래에서 ErrorCode를 구현한 Enum을 모두 찾는다. 새 도메인을 만들어도 고칠 필요가 없다.
    private List<ErrorCode> findAllErrorCodes() {
        ClassPathScanningCandidateComponentProvider scanner =
                new ClassPathScanningCandidateComponentProvider(false);
        scanner.addIncludeFilter(new AssignableTypeFilter(ErrorCode.class));

        return scanner.findCandidateComponents("com.notealone").stream()
                .map(bean -> ClassUtils.resolveClassName(bean.getBeanClassName(), null))
                .filter(Class::isEnum)
                .flatMap(type -> Arrays.stream(type.getEnumConstants()))
                .map(ErrorCode.class::cast)
                .toList();
    }
}
