package academy.format;

import academy.stats.StatsResult;
import java.time.DayOfWeek;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

public class JsonFormatter implements Formatter {
    @Override
    public String format(StatsResult result) {
        List<String> jsonParts = new ArrayList<>();

        // files (пока пустой массив, так как информация о файлах не собирается)
        jsonParts.add("\"files\": []");

        // requestsPerDate
        jsonParts.add("\"requestsPerDate\": " + formatRequestsPerDate(result));

        // resources
        jsonParts.add("\"resources\": " + formatResources(result));

        // responseCodes
        jsonParts.add("\"responseCodes\": " + formatResponseCodes(result));

        // responseSizeInBytes
        jsonParts.add("\"responseSizeInBytes\": " + formatResponseSize(result));

        // totalRequestsCount
        jsonParts.add("\"totalRequestsCount\": " + result.totalRequests());

        // uniqueProtocols
        jsonParts.add("\"uniqueProtocols\": " + formatUniqueProtocols(result));

        return String.format("{%n " + String.join(",%n ", jsonParts) + "%n}");
    }

    private String formatRequestsPerDate(StatsResult result) {
        List<String> dateEntries = result.requestsPerDate().entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .map(entry -> {
                    String date = entry.getKey().toString();
                    long count = entry.getValue();
                    double percentage = count * 100.0 / result.totalRequests();
                    String weekday = getWeekday(entry.getKey());
                    return String.format(
                            "{%n \"date\": \"%s\",%n \"totalRequestsCount\": %d,%n \"totalRequestsPercentage\": %.2f,%n \"weekday\": \"%s\"%n }",
                            date, count, percentage, weekday);
                })
                .collect(Collectors.toList());
        return String.format("[%n " + String.join(",%n ", dateEntries) + "%n ]");
    }

    private String formatResources(StatsResult result) {
        List<String> resourceEntries = result.requestsByPath().entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .map(entry -> String.format(
                        "{%n \"resource\": \"%s\",%n \"totalRequestsCount\": %d%n }",
                        escapeJson(entry.getKey()), entry.getValue()))
                .collect(Collectors.toList());
        return String.format("[%n " + String.join(",%n ", resourceEntries) + "%n ]");
    }

    private String formatResponseCodes(StatsResult result) {
        List<String> codeEntries = result.requestsByStatus().entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .map(entry -> String.format(
                        "{%n \"code\": %d,%n \"totalResponsesCount\": %d%n }", entry.getKey(), entry.getValue()))
                .collect(Collectors.toList());
        return String.format("[%n " + String.join(",%n ", codeEntries) + "%n ]");
    }

    private String formatResponseSize(StatsResult result) {
        return String.format(
                "{%n \"average\": %.2f,%n \"max\": %.1f,%n \"p95\": %.1f%n }",
                result.averageBytes(), (double) result.maxBytes(), result.p95Bytes());
    }

    private String formatUniqueProtocols(StatsResult result) {
        List<String> protocols = result.uniqueProtocols().stream().sorted().collect(Collectors.toList());
        return "["
                + protocols.stream()
                        .map(protocol -> "\"" + escapeJson(protocol) + "\"")
                        .collect(Collectors.joining(", "))
                + "]";
    }

    private String getWeekday(java.time.LocalDate date) {
        DayOfWeek dayOfWeek = date.getDayOfWeek();
        return dayOfWeek.getDisplayName(TextStyle.FULL, Locale.ENGLISH);
    }

    private String escapeJson(String str) {
        return str.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }
}
