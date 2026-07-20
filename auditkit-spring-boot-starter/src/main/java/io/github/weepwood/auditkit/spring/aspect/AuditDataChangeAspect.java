package io.github.weepwood.auditkit.spring.aspect;

import io.github.weepwood.auditkit.core.*;
import io.github.weepwood.auditkit.spring.annotation.AuditDataChange;
import io.github.weepwood.auditkit.spring.support.*;
import jakarta.servlet.http.HttpServletRequest;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;

@Aspect
public class AuditDataChangeAspect {
    private final AuditEventPublisher publisher;
    private final AuditActorProvider actorProvider;
    private final AuditValueSanitizer sanitizer;
    private final AuditDiffService diffService;
    private final AuditExpressionEvaluator expressions = new AuditExpressionEvaluator();

    public AuditDataChangeAspect(AuditEventPublisher publisher, AuditActorProvider actorProvider,
                                 AuditValueSanitizer sanitizer, AuditDiffService diffService) {
        this.publisher = publisher;
        this.actorProvider = actorProvider;
        this.sanitizer = sanitizer;
        this.diffService = diffService;
    }

    @Around("@annotation(annotation)")
    public Object around(ProceedingJoinPoint joinPoint, AuditDataChange annotation) throws Throwable {
        Object before = expressions.evaluate(annotation.before(), joinPoint, null);
        Object result = null;
        Throwable failure = null;
        try {
            result = joinPoint.proceed();
            return result;
        } catch (Throwable ex) {
            failure = ex;
            throw ex;
        } finally {
            Object after = failure == null ? expressions.evaluate(annotation.after(), joinPoint, result) : null;
            HttpServletRequest request = HttpRequestContext.currentRequest();
            String beforeValue = sanitizer.sanitize(before);
            String afterValue = sanitizer.sanitize(after);
            AuditEvent.Builder event = AuditEvent.builder(AuditEventType.DATA_CHANGE, annotation.value())
                    .actor(actorProvider.currentActor())
                    .traceId(TraceIdHolder.current())
                    .sourceIp(HttpRequestContext.clientIp(request))
                    .http(request == null ? null : request.getMethod(), request == null ? null : request.getRequestURI())
                    .resource(annotation.resourceType(), stringify(expressions.evaluate(annotation.resourceId(), joinPoint, result)))
                    .changes(beforeValue, afterValue)
                    .metadata(java.util.Map.of("changes", diffService.diff(beforeValue, afterValue)));
            if (failure != null) event.outcome(AuditOutcome.FAILURE).error(resolveCode(failure), safeMessage(failure));
            publisher.publish(event.build());
        }
    }

    private String stringify(Object value) { return value == null ? null : String.valueOf(value); }
    private String resolveCode(Throwable failure) {
        return failure instanceof AuditKitBusinessException ex ? ex.errorCode().code() : failure.getClass().getSimpleName();
    }
    private String safeMessage(Throwable failure) {
        String value = failure.getMessage();
        return value == null ? failure.getClass().getSimpleName() : value.substring(0, Math.min(value.length(), 1000));
    }
}
