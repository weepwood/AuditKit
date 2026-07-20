package io.github.weepwood.auditkit.demo;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class AuditKitDemoApplicationTest {
    @Autowired JdbcTemplate jdbcTemplate;

    @Test
    void schemaIsInitialized() {
        Integer count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM audit_event", Integer.class);
        assertThat(count).isZero();
    }
}
