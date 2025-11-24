package academy.format;

import academy.stats.StatsResult;
import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.*;
import java.util.stream.Collectors;

public class JsonFormatter implements Formatter {

    @Override
    public String format(StatsResult result) {

        List<String> jsonParts = List.of(
                "\"files\": []",
                "\"requestsPerDate\": " + formatRequestsPerDate(result),
                "\"resources\": " + formatResources(result),
                "\"responseCodes\": " + formatResponseCodes(result),
                "\"responseSizeInBytes\": " + formatSizes(result),
                "\"totalRequestsCount\": " + result.totalRequests());

        return String.format("{%n  %s%n}", String.join("," + System.lineSeparator() + "  ", jsonParts));
    }

    private String formatRequestsPerDate(StatsResult r) {
        List<String> entries = r.requestsPerDate().entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .map(e -> {
                    String date = String.valueOf(e.getKey());
                    long count = e.getValue();
                    double pct = count * 100.0 / r.totalRequests();

                    String weekday =
                            LocalDate.parse(date).getDayOfWeek().getDisplayName(TextStyle.FULL, Locale.ENGLISH);

                    return String.format(
                            "{%n  \"date\": \"%s\",%n  \"totalRequestsCount\": %d,%n  \"totalRequestsPercentage\": %.2f,%n  \"weekday\": \"%s\"%n}",
                            date, count, pct, weekday);
                })
                .collect(Collectors.toList());

        String joined = String.join("," + System.lineSeparator(), entries);
        return "[" + System.lineSeparator() + "    " + joined + System.lineSeparator() + "  ]";
    }

    private String formatResources(StatsResult r) {
        List<String> entries = r.requestsByPath().entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .map(e -> String.format(
                        "{%n  \"resource\": \"%s\",%n  \"totalRequestsCount\": %d%n}",
                        escapeJson(e.getKey()), e.getValue()))
                .collect(Collectors.toList());

        String joined = String.join("," + System.lineSeparator(), entries);
        return "[" + System.lineSeparator() + "    " + joined + System.lineSeparator() + "  ]";
    }

    private String formatResponseCodes(StatsResult r) {
        List<String> entries = r.requestsByStatus().entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .map(e ->
                        String.format("{%n  \"code\": %d,%n  \"totalResponsesCount\": %d%n}", e.getKey(), e.getValue()))
                .collect(Collectors.toList());

        String joined = String.join("," + System.lineSeparator(), entries);
        return "[" + System.lineSeparator() + "    " + joined + System.lineSeparator() + "  ]";
    }

    private String formatSizes(StatsResult r) {
        return String.format(
                "{%n  \"average\": %.2f,%n  \"max\": %d,%n  \"p95\": %d%n}", r.avgSize(), r.maxSize(), r.p95Size());
    }

    private String escapeJson(String s) {
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
