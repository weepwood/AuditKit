package io.github.weepwood.auditkit.spring.aspect;

import io.github.weepwood.auditkit.core.*;
import io.github.weepwood.auditkit.spring.annotation.AuditOperation;
import io.github.weepwood.auditkit.spring.support.*;
import jakarta.servlet.http.HttpServletRequest;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;

import java.util.LinkedHashMap;
import java.util.Map;

@Aspect
public class AuditOperationAspect {
    private final AuditEventPublisher publisher;
    private final AuditActorProvider actorProvider;
    private final AuditValueSanitizer sanitizer;
    private final AuditExpressionEvaluator expressions = new AuditExpressionEvaluator();

    public AuditOperationAspect(AuditEventPublisher publisher, AuditActorProvider actorProvider, AuditValueSanitizer sanitizer) {
        this.publisher = publisher;
        this.actorProvider = actorProvider;
        this.sanitizer = sanitizer;
    }

    @Around("@annotation(annotation)")
    public Object around(ProceedingJoinPoint joinPoint, AuditOperation annotation) throws Throwable {
        long started = System.nanoTime();
        Object result = null;
        Throwable failure = null;
        try {
            result = joinPoint.proceed();
            return result;
        } catch (Throwable ex) {
            failure = ex;
            throw ex;
        } finally {
            HttpServletRequest request = HttpRequestContext.currentRequest();
            Map<String, Object> metadata = new LinkedHashMap<>();
            if (annotation.includeArguments()) metadata.put("arguments", sanitizer.sanitize(joinPoint.getArgs()));
            AuditEvent.Builder event = AuditEvent.builder(AuditEventType.OPERATION, annotation.value())
                    .actor(actorProvider.currentActor())
                    .traceId(TraceIdHolder.current())
                    .durationMs((System.nanoTime() - started) / 1_000_000)
                    .sourceIp(HttpRequestContext.clientIp(request))
                    .http(request == null ? null : request.getMethod(), request == null ? null : request.getRequestURI())
                    .resource(annotation.resourceType(), stringify(expressions.evaluate(annotation.resourceId(), joinPoint, result)))
                    .metadata(metadata);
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
