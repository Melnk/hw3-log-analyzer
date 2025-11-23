package academy.stats;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Set;

public record StatsResult(
        long totalRequests,
        Map<Integer, Long> requestsByStatus,
        Map<String, Long> requestsByIp,
        Map<String, Long> requestsByPath,
        long totalBytes,
        LocalDateTime firstRequest,
        LocalDateTime lastRequest,
        Map<LocalDate, Long> requestsPerDate, // новый
        Set<String> uniqueProtocols // новый
        ) {}
