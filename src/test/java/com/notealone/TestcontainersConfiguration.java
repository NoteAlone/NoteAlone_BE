package com.notealone;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.postgresql.PostgreSQLContainer;

// DB를 쓰는 테스트에 @Import로 붙인다. application-local.yaml의 DB 대신 이 컨테이너에 연결된다.
@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfiguration {

    // 테스트마다 새로 띄우지 않고 하나를 같이 쓴다. 버전은 docker-compose.yml과 맞춘다.
    private static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18");

    @Bean
    @ServiceConnection
    PostgreSQLContainer postgres() {
        return POSTGRES;
    }
}
