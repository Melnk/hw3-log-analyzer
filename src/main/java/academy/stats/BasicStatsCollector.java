package academy.stats;

import academy.model.LogEntry;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

public class BasicStatsCollector implements StatsCollector {

    private long totalRequests = 0;
    private long totalBytes = 0;

    private LocalDateTime firstRequest = null;
    private LocalDateTime lastRequest = null;

    private final Map<Integer, Long> requestsByStatus = new HashMap<>();
    private final Map<String, Long> requestsByIp = new HashMap<>();
    private final Map<String, Long> requestsByPath = new HashMap<>();
    private final Map<LocalDate, Long> requestsPerDate = new HashMap<>();

    private final List<Long> responseSizes = new ArrayList<>();

    @Override
    public void consume(LogEntry e) {
        totalRequests++;
        totalBytes += e.bytes();
        responseSizes.add(e.bytes());

        requestsByStatus.merge(e.status(), 1L, Long::sum);
        requestsByIp.merge(e.ip(), 1L, Long::sum);
        requestsByPath.merge(e.path(), 1L, Long::sum);

        LocalDateTime ts = e.timestamp();
        if (firstRequest == null || ts.isBefore(firstRequest)) firstRequest = ts;
        if (lastRequest == null || ts.isAfter(lastRequest)) lastRequest = ts;

        requestsPerDate.merge(ts.toLocalDate(), 1L, Long::sum);
    }

    @Override
    public StatsResult build() {
        double avg = responseSizes.stream().mapToLong(Long::longValue).average().orElse(0);

        long max = responseSizes.stream().mapToLong(Long::longValue).max().orElse(0);

        long p95 = 0;
        if (!responseSizes.isEmpty()) {
            List<Long> sorted = new ArrayList<>(responseSizes);
            sorted.sort(Long::compare);
            int index = (int) Math.ceil(sorted.size() * 0.95) - 1;
            p95 = sorted.get(Math.max(index, 0));
        }

        return new StatsResult(
                totalRequests,
                Map.copyOf(requestsByStatus),
                Map.copyOf(requestsByIp),
                Map.copyOf(requestsByPath),
                totalBytes,
                firstRequest,
                lastRequest,
                Map.copyOf(requestsPerDate),
                avg,
                max,
                p95);
    }
}
