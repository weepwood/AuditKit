package io.github.weepwood.auditkit.spring.error;

import io.github.weepwood.auditkit.core.*;
import io.github.weepwood.auditkit.spring.support.*;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class AuditKitExceptionHandler {
    private final AuditEventPublisher publisher;
    private final AuditActorProvider actorProvider;

    public AuditKitExceptionHandler(AuditEventPublisher publisher, AuditActorProvider actorProvider) {
        this.publisher = publisher;
        this.actorProvider = actorProvider;
    }

    @ExceptionHandler(AuditKitBusinessException.class)
    public ProblemDetail handle(AuditKitBusinessException exception) {
        var code = exception.errorCode();
        var request = HttpRequestContext.currentRequest();
        publisher.publish(AuditEvent.builder(AuditEventType.BUSINESS_ERROR, "business-error")
                .actor(actorProvider.currentActor())
                .outcome(AuditOutcome.FAILURE)
                .error(code.code(), exception.getMessage())
                .traceId(TraceIdHolder.current())
                .sourceIp(HttpRequestContext.clientIp(request))
                .http(request == null ? null : request.getMethod(), request == null ? null : request.getRequestURI())
                .metadata(exception.details())
                .build());
        ProblemDetail detail = ProblemDetail.forStatusAndDetail(HttpStatus.valueOf(code.httpStatus()), exception.getMessage());
        detail.setTitle(code.message());
        detail.setProperty("code", code.code());
        detail.setProperty("traceId", TraceIdHolder.current());
        detail.setProperty("details", exception.details());
        return detail;
    }
}
