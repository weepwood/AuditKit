package io.github.weepwood.auditkit.spring.slow;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.LongAdder;

public class SlowRequestRecorder {
    private final int maxRoutes;
    private final ConcurrentHashMap<String, MutableStats> stats = new ConcurrentHashMap<>();

    public SlowRequestRecorder(int maxRoutes) {
        this.maxRoutes = Math.max(10, maxRoutes);
    }

    public void record(String method, String route, long durationMs) {
        String key = method + " " + route;
        if (!stats.containsKey(key) && stats.size() >= maxRoutes) return;
        stats.computeIfAbsent(key, ignored -> new MutableStats()).record(durationMs);
    }

    public List<RouteStats> top(int limit) {
        return stats.entrySet().stream()
                .map(e -> e.getValue().snapshot(e.getKey()))
                .sorted(Comparator.comparingLong(RouteStats::maxMs).reversed())
                .limit(Math.max(1, limit))
                .toList();
    }

    public record RouteStats(String route, long count, double averageMs, long maxMs, Instant lastOccurredAt) {}

    private static final class MutableStats {
        private final LongAdder count = new LongAdder();
        private final LongAdder total = new LongAdder();
        private final AtomicLong max = new AtomicLong();
        private volatile Instant lastOccurredAt;
        void record(long value) {
            count.increment(); total.add(value); max.accumulateAndGet(value, Math::max); lastOccurredAt = Instant.now();
        }
        RouteStats snapshot(String route) {
            long c = count.sum();
            return new RouteStats(route, c, c == 0 ? 0 : (double) total.sum() / c, max.get(), lastOccurredAt);
        }
    }
}
