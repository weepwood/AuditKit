package io.github.weepwood.auditkit.spring.support;

import tools.jackson.databind.ObjectMapper;
import io.github.weepwood.auditkit.spring.config.AuditKitProperties;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class AuditValueSanitizerTest {
    @Test
    void masksNestedSensitiveValues() {
        var sanitizer = new AuditValueSanitizer(new ObjectMapper(), new AuditKitProperties());
        String value = sanitizer.sanitize(Map.of("username", "alice", "password", "secret", "nested", Map.of("token", "abc")));
        assertThat(value).contains("alice").doesNotContain("secret").doesNotContain("abc").contains("******");
    }
}
