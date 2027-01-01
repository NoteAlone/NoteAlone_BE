package com.notealone.global.exception;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.notealone.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class DatabaseErrorDetailTest {

    @Autowired private JdbcTemplate jdbcTemplate;

    @Test
    void DB_예외_메시지에_저장하려던_값이_담기지_않는다() {
        // PostgreSQL은 제약 조건 위반 때 저장하려던 행을 DETAIL에 담아 보낸다.
        String sql = "DO $$ BEGIN RAISE EXCEPTION 'failed' USING DETAIL = 'secret-diary'; END $$";

        assertThatThrownBy(() -> jdbcTemplate.execute(sql))
                .rootCause()
                .hasMessageContaining("failed")
                .hasMessageNotContaining("secret-diary");
    }
}
