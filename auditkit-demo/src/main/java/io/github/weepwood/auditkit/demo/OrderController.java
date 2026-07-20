package io.github.weepwood.auditkit.demo;

import io.github.weepwood.auditkit.core.AuditKitBusinessException;
import io.github.weepwood.auditkit.spring.annotation.AuditDataChange;
import io.github.weepwood.auditkit.spring.annotation.AuditOperation;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@RestController
@RequestMapping("/orders")
public class OrderController {
    private final Map<String, Order> orders = new ConcurrentHashMap<>();

    public OrderController() {
        orders.put("1001", new Order("1001", "draft", "Initial order"));
    }

    @GetMapping("/{id}")
    @AuditOperation(value = "View order", resourceType = "order", resourceId = "#id")
    public Order get(@PathVariable String id) {
        return requireOrder(id);
    }

    @PutMapping("/{id}")
    @AuditDataChange(value = "Update order", resourceType = "order", resourceId = "#id", before = "#target.snapshot(#id)", after = "#result")
    public Order update(@PathVariable String id, @RequestBody UpdateOrder request) {
        Order current = requireOrder(id);
        Order updated = new Order(id, request.status(), request.remark());
        orders.put(id, updated);
        return updated;
    }

    @GetMapping("/slow")
    public Map<String, Object> slow() throws InterruptedException {
        Thread.sleep(1_200);
        return Map.of("ok", true);
    }

    public Order snapshot(String id) { return orders.get(id); }

    private Order requireOrder(String id) {
        Order order = orders.get(id);
        if (order == null) throw new AuditKitBusinessException(DemoErrorCode.ORDER_NOT_FOUND, "Order " + id + " does not exist");
        return order;
    }

    public record Order(String id, String status, String remark) {}
    public record UpdateOrder(String status, String remark) {}
}
