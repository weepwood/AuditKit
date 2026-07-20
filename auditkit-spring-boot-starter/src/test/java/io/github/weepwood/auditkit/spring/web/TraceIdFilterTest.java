package io.github.weepwood.auditkit.spring.web;

import io.github.weepwood.auditkit.spring.config.AuditKitProperties;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.assertj.core.api.Assertions.assertThat;

class TraceIdFilterTest {
    @Test
    void acceptsSafeIncomingTraceId() throws Exception {
        var properties = new AuditKitProperties();
        var request = new MockHttpServletRequest();
        request.addHeader("X-Trace-Id", "client-trace-1234");
        var response = new MockHttpServletResponse();
        new TraceIdFilter(properties).doFilter(request, response, new MockFilterChain());
        assertThat(response.getHeader("X-Trace-Id")).isEqualTo("client-trace-1234");
    }

    @Test
    void replacesUnsafeIncomingTraceId() throws Exception {
        var properties = new AuditKitProperties();
        var request = new MockHttpServletRequest();
        request.addHeader("X-Trace-Id", "bad value with spaces");
        var response = new MockHttpServletResponse();
        new TraceIdFilter(properties).doFilter(request, response, new MockFilterChain());
        assertThat(response.getHeader("X-Trace-Id")).matches("[a-f0-9]{32}");
    }
}
