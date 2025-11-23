package academy.model;

import java.time.LocalDateTime;

public record LogEntry(
        String ip,
        LocalDateTime timestamp,
        String method,
        String path,
        String protocol,
        int status,
        long bytes,
        String userAgent,
        String referrer) {}
