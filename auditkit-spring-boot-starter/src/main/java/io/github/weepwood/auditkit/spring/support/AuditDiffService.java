package io.github.weepwood.auditkit.spring.support;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

public class AuditDiffService {
    private static final int MAX_CHANGES = 200;
    private final ObjectMapper objectMapper;

    public AuditDiffService(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public List<FieldChange> diff(String beforeJson, String afterJson) {
        if (beforeJson == null && afterJson == null) return List.of();
        try {
            JsonNode before = beforeJson == null ? null : objectMapper.readTree(beforeJson);
            JsonNode after = afterJson == null ? null : objectMapper.readTree(afterJson);
            List<FieldChange> changes = new ArrayList<>();
            compare("$", before, after, changes);
            return List.copyOf(changes);
        } catch (RuntimeException ex) {
            return Objects.equals(beforeJson, afterJson)
                    ? List.of()
                    : List.of(new FieldChange("$", beforeJson, afterJson));
        }
    }

    private void compare(String path, JsonNode before, JsonNode after, List<FieldChange> changes) {
        if (changes.size() >= MAX_CHANGES || Objects.equals(before, after)) return;
        if (before != null && after != null && before.isObject() && after.isObject()) {
            Set<String> names = new LinkedHashSet<>();
            names.addAll(before.propertyNames());
            names.addAll(after.propertyNames());
            for (String name : names) {
                compare(path + "." + name, before.get(name), after.get(name), changes);
                if (changes.size() >= MAX_CHANGES) return;
            }
            return;
        }
        if (before != null && after != null && before.isArray() && after.isArray()) {
            int size = Math.max(before.size(), after.size());
            for (int i = 0; i < size; i++) {
                compare(path + "[" + i + "]", i < before.size() ? before.get(i) : null,
                        i < after.size() ? after.get(i) : null, changes);
                if (changes.size() >= MAX_CHANGES) return;
            }
            return;
        }
        changes.add(new FieldChange(path, jsonValue(before), jsonValue(after)));
    }

    private Object jsonValue(JsonNode node) {
        if (node == null || node.isNull()) return null;
        if (node.isValueNode()) return node.toString();
        return node.toString();
    }

    public record FieldChange(String path, Object before, Object after) {}
}
