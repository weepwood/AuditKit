package io.github.weepwood.auditkit.spring.support;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;
import io.github.weepwood.auditkit.spring.config.AuditKitProperties;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

public class AuditValueSanitizer {
    private final ObjectMapper objectMapper;
    private final Set<String> sensitiveKeys;
    private final int maxLength;

    public AuditValueSanitizer(ObjectMapper objectMapper, AuditKitProperties properties) {
        this.objectMapper = objectMapper;
        this.sensitiveKeys = new HashSet<>();
        properties.getMasking().getSensitiveKeys().forEach(k -> sensitiveKeys.add(k.toLowerCase(Locale.ROOT)));
        this.maxLength = Math.max(256, properties.getMasking().getMaxPayloadLength());
    }

    public String sanitize(Object value) {
        if (value == null) return null;
        try {
            JsonNode tree = objectMapper.valueToTree(value);
            mask(tree);
            return truncate(objectMapper.writeValueAsString(tree));
        } catch (IllegalArgumentException | JacksonException ex) {
            return truncate(String.valueOf(value));
        }
    }

    private void mask(JsonNode node) {
        if (node instanceof ObjectNode objectNode) {
            for (String field : objectNode.propertyNames()) {
                if (sensitiveKeys.contains(field.toLowerCase(Locale.ROOT))) {
                    objectNode.set(field, objectMapper.valueToTree("******"));
                } else {
                    mask(objectNode.get(field));
                }
            }
        } else if (node instanceof ArrayNode arrayNode) {
            arrayNode.forEach(this::mask);
        }
    }

    private String truncate(String value) {
        return value.length() <= maxLength ? value : value.substring(0, maxLength) + "…[truncated]";
    }
}
