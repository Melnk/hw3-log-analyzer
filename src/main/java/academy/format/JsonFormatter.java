package academy.format;

import academy.stats.StatsResult;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

public class JsonFormatter implements Formatter {

    private static final DateTimeFormatter ISO_FORMAT = DateTimeFormatter.ISO_DATE_TIME;

    @Override
    public String format(StatsResult result) {
        return String.format(
                "{%n" + "  \"totalRequests\": %d,%n"
                        + "  \"totalBytes\": %d,%n"
                        + "  \"firstRequest\": %s,%n"
                        + "  \"lastRequest\": %s,%n"
                        + "  \"requestsByStatus\": %s,%n"
                        + "  \"requestsByIp\": %s,%n"
                        + "  \"requestsByPath\": %s,%n"
                        + "  \"requestsPerDate\": %s,%n"
                        + "  \"uniqueProtocols\": %s%n"
                        + "}",
                result.totalRequests(),
                result.totalBytes(),
                formatDateTime(result.firstRequest()),
                formatDateTime(result.lastRequest()),
                toJson(result.requestsByStatus()),
                toJson(result.requestsByIp()),
                toJson(result.requestsByPath()),
                toJson(result.requestsPerDate()),
                toJsonSet(result.uniqueProtocols()));
    }

    private String formatDateTime(java.time.LocalDateTime dateTime) {
        if (dateTime == null) {
            return "null";
        }
        return "\"" + dateTime.format(ISO_FORMAT) + "\"";
    }

    private String toJson(Map<?, Long> map) {
        return map.entrySet().stream()
                .map(e -> "\"%s\": %d".formatted(escapeJson(e.getKey().toString()), e.getValue()))
                .collect(Collectors.joining(", ", "{", "}"));
    }

    private String toJsonSet(Set<String> set) {
        return set.stream().map(s -> "\"" + escapeJson(s) + "\"").collect(Collectors.joining(", ", "[", "]"));
    }

    private String escapeJson(String str) {
        return str.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }
}
