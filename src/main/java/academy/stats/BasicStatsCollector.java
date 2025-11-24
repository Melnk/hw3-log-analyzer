package academy.stats;

import academy.model.LogEntry;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

public class BasicStatsCollector implements StatsCollector {
    private long totalRequests = 0;
    private long totalBytes = 0;
    private LocalDateTime firstRequest = null;
    private LocalDateTime lastRequest = null;
    private final Map<Integer, Long> requestsByStatus = new HashMap<>();
    private final Map<String, Long> requestsByIp = new HashMap<>();
    private final Map<String, Long> requestsByPath = new HashMap<>();
    private final Map<LocalDate, Long> requestsPerDate = new HashMap<>();
    private final Set<String> uniqueProtocols = new HashSet<>();
    private final List<Long> responseSizes = new ArrayList<>();

    @Override
    public void consume(LogEntry entry) {
        totalRequests++;
        totalBytes += entry.bytes();
        responseSizes.add(entry.bytes());

        requestsByStatus.merge(entry.status(), 1L, Long::sum);
        requestsByIp.merge(entry.ip(), 1L, Long::sum);
        requestsByPath.merge(entry.path(), 1L, Long::sum);
        uniqueProtocols.add(entry.protocol());

        LocalDateTime ts = entry.timestamp();
        if (firstRequest == null || ts.isBefore(firstRequest)) {
            firstRequest = ts;
        }
        if (lastRequest == null || ts.isAfter(lastRequest)) {
            lastRequest = ts;
        }

        LocalDate date = ts.toLocalDate();
        requestsPerDate.merge(date, 1L, Long::sum);
    }

    @Override
    public StatsResult build() {
        // Вычисление статистики по размерам ответов
        double average = calculateAverage();
        long max = calculateMax();
        double p95 = calculatePercentile(95);

        return new StatsResult(
                totalRequests,
                Map.copyOf(requestsByStatus),
                Map.copyOf(requestsByIp),
                Map.copyOf(requestsByPath),
                totalBytes,
                firstRequest,
                lastRequest,
                Map.copyOf(requestsPerDate),
                average,
                max,
                p95,
                Set.copyOf(uniqueProtocols));
    }

    private double calculateAverage() {
        if (responseSizes.isEmpty()) {
            return 0.0;
        }
        return responseSizes.stream().mapToLong(Long::longValue).average().orElse(0.0);
    }

    private long calculateMax() {
        if (responseSizes.isEmpty()) {
            return 0L;
        }
        return responseSizes.stream().mapToLong(Long::longValue).max().orElse(0L);
    }

    private double calculatePercentile(int percentile) {
        if (responseSizes.isEmpty()) {
            return 0.0;
        }

        List<Long> sorted = responseSizes.stream().sorted().collect(Collectors.toList());

        double index = (percentile / 100.0) * (sorted.size() - 1);
        int lower = (int) Math.floor(index);
        int upper = (int) Math.ceil(index);

        if (lower == upper) {
            return sorted.get(lower);
        }

        double weight = index - lower;
        return sorted.get(lower) * (1 - weight) + sorted.get(upper) * weight;
    }
}
