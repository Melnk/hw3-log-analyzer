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

        return """
        {
          "totalRequests": %d,
          "totalBytes": %d,
          "firstRequest": "%s",
          "lastRequest": "%s",
          "requestsByStatus": %s,
          "requestsByIp": %s,
          "requestsByPath": %s,
          "requestsPerDate": %s,
          "uniqueProtocols": %s
        }
        """
                .formatted(
                        result.totalRequests(),
                        result.totalBytes(),
                        result.firstRequest() != null ? result.firstRequest().format(ISO_FORMAT) : "",
                        result.lastRequest() != null ? result.lastRequest().format(ISO_FORMAT) : "",
                        toJson(result.requestsByStatus()),
                        toJson(result.requestsByIp()),
                        toJson(result.requestsByPath()),
                        toJson(result.requestsPerDate()),
                        toJsonSet(result.uniqueProtocols()));
    }

    private String toJson(Map<?, Long> map) {
        return map.entrySet().stream()
                .map(e -> "\"%s\": %d".formatted(e.getKey(), e.getValue()))
                .collect(Collectors.joining(", ", "{", "}"));
    }

    private String toJsonSet(Set<String> set) {
        return set.stream().map(s -> "\"" + s + "\"").collect(Collectors.joining(", ", "[", "]"));
    }
}
