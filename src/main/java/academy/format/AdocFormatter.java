package academy.format;

import academy.stats.StatsResult;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.Map;
import java.util.stream.Collectors;

public class AdocFormatter implements Formatter {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Override
    public String format(StatsResult result) {
        var sb = new StringBuilder();
        sb.append("= Отчёт по логам\n\n");

        sb.append("== Общая информация\n\n");
        sb.append("* Количество запросов: ").append(result.totalRequests()).append("\n");
        sb.append("* Общий размер ответов: ").append(result.totalBytes()).append(" bytes\n");
        sb.append("* Первая запись: ")
                .append(result.firstRequest() != null ? result.firstRequest().format(DATE_FORMAT) : "-")
                .append("\n");
        sb.append("* Последняя запись: ")
                .append(result.lastRequest() != null ? result.lastRequest().format(DATE_FORMAT) : "-")
                .append("\n\n");

        sb.append("== Запросы по статусам\n\n");
        for (var e : sortByValueDesc(result.requestsByStatus())) {
            sb.append("* ")
                    .append(e.getKey())
                    .append(" -> ")
                    .append(e.getValue())
                    .append("\n");
        }

        sb.append("\n== Топ путей\n\n");
        for (var e : sortByValueDesc(result.requestsByPath())) {
            sb.append("* ")
                    .append(e.getKey())
                    .append(" -> ")
                    .append(e.getValue())
                    .append("\n");
        }

        sb.append("\n== Уникальные IP\n\n");
        for (var ip : result.requestsByIp().keySet()) {
            sb.append("* ").append(ip).append("\n");
        }

        sb.append("\n== Запросы по датам\n\n");
        result.requestsPerDate().entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .forEach(e -> sb.append("* ")
                        .append(e.getKey())
                        .append(" -> ")
                        .append(e.getValue())
                        .append("\n"));

        sb.append("\n== Уникальные протоколы\n\n");
        result.uniqueProtocols().forEach(p -> sb.append("* ").append(p).append("\n"));

        return sb.toString();
    }

    private <K> java.util.List<Map.Entry<K, Long>> sortByValueDesc(Map<K, Long> map) {
        return map.entrySet().stream()
                .sorted(Map.Entry.<K, Long>comparingByValue(Comparator.reverseOrder()))
                .collect(Collectors.toList());
    }
}
