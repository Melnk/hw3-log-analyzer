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
    private final Set<String> uniqueProtocols = new HashSet<>();

    @Override
    public void consume(LogEntry entry) {
        totalRequests++;
        totalBytes += entry.bytes();
        requestsByStatus.merge(entry.status(), 1L, Long::sum);
        requestsByIp.merge(entry.ip(), 1L, Long::sum);
        requestsByPath.merge(entry.path(), 1L, Long::sum);

        LocalDateTime ts = entry.timestamp();
        if (firstRequest == null || ts.isBefore(firstRequest)) firstRequest = ts;
        if (lastRequest == null || ts.isAfter(lastRequest)) lastRequest = ts;

        // Новый функционал:
        LocalDate date = ts.toLocalDate();
        requestsPerDate.merge(date, 1L, Long::sum);
        uniqueProtocols.add(entry.protocol());
    }

    @Override
    public StatsResult build() {
        return new StatsResult(
                totalRequests,
                Map.copyOf(requestsByStatus),
                Map.copyOf(requestsByIp),
                Map.copyOf(requestsByPath),
                totalBytes,
                firstRequest,
                lastRequest,
                Map.copyOf(requestsPerDate),
                Set.copyOf(uniqueProtocols));
    }
}
