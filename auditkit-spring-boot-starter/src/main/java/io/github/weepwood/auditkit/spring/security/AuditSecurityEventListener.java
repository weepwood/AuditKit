package io.github.weepwood.auditkit.spring.security;

import io.github.weepwood.auditkit.core.*;
import io.github.weepwood.auditkit.spring.support.HttpRequestContext;
import io.github.weepwood.auditkit.spring.support.TraceIdHolder;
import org.springframework.context.ApplicationEvent;
import org.springframework.context.ApplicationListener;
import org.springframework.security.authentication.event.AbstractAuthenticationFailureEvent;
import org.springframework.security.authentication.event.AuthenticationSuccessEvent;
import org.springframework.security.authorization.event.AuthorizationDeniedEvent;
import org.springframework.security.core.Authentication;
import org.springframework.security.authentication.event.LogoutSuccessEvent;

public class AuditSecurityEventListener implements ApplicationListener<ApplicationEvent> {
    private final AuditEventPublisher publisher;

    public AuditSecurityEventListener(AuditEventPublisher publisher) {
        this.publisher = publisher;
    }

    @Override
    public void onApplicationEvent(ApplicationEvent event) {
        if (event instanceof AuthenticationSuccessEvent success) {
            publish(AuditEventType.LOGIN_SUCCESS, "login", success.getAuthentication(), AuditOutcome.SUCCESS, null);
        } else if (event instanceof AbstractAuthenticationFailureEvent failure) {
            publish(AuditEventType.LOGIN_FAILURE, "login", failure.getAuthentication(), AuditOutcome.FAILURE, failure.getException());
        } else if (event instanceof LogoutSuccessEvent logout) {
            publish(AuditEventType.LOGOUT, "logout", logout.getAuthentication(), AuditOutcome.SUCCESS, null);
        } else if (event instanceof AuthorizationDeniedEvent<?> denied) {
            publish(AuditEventType.PERMISSION_DENIED, "authorization", denied.getAuthentication().get(), AuditOutcome.DENIED, null);
        }
    }

    private void publish(AuditEventType type, String action, Authentication authentication, AuditOutcome outcome, Throwable error) {
        var request = HttpRequestContext.currentRequest();
        AuditActor actor = authentication == null ? AuditActor.anonymous() : new AuditActor(authentication.getName(), authentication.getName());
        AuditEvent.Builder builder = AuditEvent.builder(type, action)
                .actor(actor).outcome(outcome).traceId(TraceIdHolder.current())
                .sourceIp(HttpRequestContext.clientIp(request))
                .http(request == null ? null : request.getMethod(), request == null ? null : request.getRequestURI());
        if (error != null) builder.error(error.getClass().getSimpleName(), error.getMessage());
        publisher.publish(builder.build());
    }
}
