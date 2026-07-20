package io.github.weepwood.auditkit.spring.retention;

import tools.jackson.databind.ObjectMapper;
import io.github.weepwood.auditkit.core.AuditEvent;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.zip.GZIPOutputStream;

public class AuditArchiveWriter {
    private static final DateTimeFormatter NAME_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss").withZone(ZoneOffset.UTC);
    private final ObjectMapper objectMapper;

    public AuditArchiveWriter(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public Path write(Path directory, List<AuditEvent> events) throws IOException {
        Files.createDirectories(directory);
        Path file = directory.resolve("audit-" + NAME_FORMAT.format(Instant.now()) + "-" + events.getFirst().id() + ".jsonl.gz");
        try (var output = Files.newOutputStream(file, StandardOpenOption.CREATE_NEW);
             var gzip = new GZIPOutputStream(output);
             var writer = new BufferedWriter(new java.io.OutputStreamWriter(gzip, StandardCharsets.UTF_8))) {
            for (AuditEvent event : events) {
                writer.write(objectMapper.writeValueAsString(event));
                writer.newLine();
            }
        }
        return file;
    }
}
