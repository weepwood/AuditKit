package io.github.weepwood.auditkit.spring.web;

import io.github.weepwood.auditkit.core.*;
import io.github.weepwood.auditkit.spring.config.AuditKitProperties;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.io.PrintWriter;
import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("${auditkit.api.base-path:/auditkit/api}")
public class AuditQueryController {
    private final AuditEventRepository repository;
    private final AuditKitProperties properties;

    public AuditQueryController(AuditEventRepository repository, AuditKitProperties properties) {
        this.repository = repository;
        this.properties = properties;
    }

    @GetMapping("/events")
    public List<AuditEvent> search(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
            @RequestParam(required = false) AuditEventType eventType,
            @RequestParam(required = false) String actorId,
            @RequestParam(required = false) String traceId,
            @RequestParam(required = false) String resourceType,
            @RequestParam(required = false) String resourceId,
            @RequestParam(required = false) AuditOutcome outcome,
            @RequestParam(defaultValue = "100") int limit,
            @RequestParam(defaultValue = "0") int offset) {
        return repository.search(new AuditSearchCriteria(from, to, eventType, actorId, traceId, resourceType, resourceId, outcome, limit, offset));
    }

    @GetMapping(value = "/events/export", produces = "text/csv")
    public void export(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
            HttpServletResponse response) throws IOException {
        int max = properties.getApi().getMaxExportRows();
        List<AuditEvent> rows = repository.search(new AuditSearchCriteria(from, to, null, null, null, null, null, null, max, 0));
        response.setCharacterEncoding("UTF-8");
        response.setHeader("Content-Disposition", "attachment; filename=audit-events.csv");
        PrintWriter writer = response.getWriter();
        writer.write('\ufeff');
        writer.println("id,occurredAt,eventType,action,actorId,outcome,errorCode,traceId,durationMs,requestPath,resourceType,resourceId,message");
        for (AuditEvent e : rows) {
            writer.println(String.join(",", csv(e.id()), csv(e.occurredAt()), csv(e.eventType()), csv(e.action()),
                    csv(e.actorId()), csv(e.outcome()), csv(e.errorCode()), csv(e.traceId()), csv(e.durationMs()),
                    csv(e.requestPath()), csv(e.resourceType()), csv(e.resourceId()), csv(e.message())));
        }
    }

    private String csv(Object value) {
        String text = value == null ? "" : String.valueOf(value);
        return '"' + text.replace("\"", "\"\"") + '"';
    }
}
