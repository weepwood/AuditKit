package io.github.weepwood.auditkit.spring.support;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.assertThat;

class AuditDiffServiceTest {
    @Test
    void reportsChangedPaths() {
        var diff = new AuditDiffService(new ObjectMapper());
        var changes = diff.diff("{\"status\":\"draft\",\"amount\":10}", "{\"status\":\"approved\",\"amount\":10}");
        assertThat(changes).extracting(AuditDiffService.FieldChange::path).containsExactly("$.status");
    }
}
