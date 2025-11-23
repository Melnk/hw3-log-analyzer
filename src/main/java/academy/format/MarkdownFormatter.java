package academy.format;

import academy.stats.StatsResult;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.Map;
import java.util.stream.Collectors;

public class MarkdownFormatter implements Formatter {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Override
    public String format(StatsResult result) {
        var sb = new StringBuilder();

        sb.append("#### Общая информация\n\n");
        sb.append("| Метрика | Значение |\n");
        sb.append("|:-------|---------:|\n");
        sb.append("| Количество запросов | ").append(result.totalRequests()).append(" |\n");
        sb.append("| Общий размер ответов (bytes) | ")
                .append(result.totalBytes())
                .append(" |\n");
        sb.append("| Первая запись | ")
                .append(result.firstRequest() != null ? result.firstRequest().format(DATE_FORMAT) : "-")
                .append(" |\n");
        sb.append("| Последняя запись | ")
                .append(result.lastRequest() != null ? result.lastRequest().format(DATE_FORMAT) : "-")
                .append(" |\n\n");

        sb.append("#### Запросы по статусам\n\n");
        sb.append("| Код | Количество |\n");
        sb.append("|:---:|-----------:|\n");
        for (var e : sortByValueDesc(result.requestsByStatus())) {
            sb.append("| ")
                    .append(e.getKey())
                    .append(" | ")
                    .append(e.getValue())
                    .append(" |\n");
        }

        sb.append("\n#### Топ путей\n\n");
        sb.append("| Путь | Количество |\n");
        sb.append("|:-----|-----------:|\n");
        for (var e : sortByValueDesc(result.requestsByPath())) {
            sb.append("| ")
                    .append(e.getKey())
                    .append(" | ")
                    .append(e.getValue())
                    .append(" |\n");
        }

        sb.append("\n#### Запросы по датам\n\n");
        sb.append("| Дата | Кол-во запросов |\n");
        sb.append("|:----|----------------:|\n");
        result.requestsPerDate().entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .forEach(e -> sb.append("| ")
                        .append(e.getKey())
                        .append(" | ")
                        .append(e.getValue())
                        .append(" |\n"));

        sb.append("\n#### Уникальные протоколы\n\n");
        result.uniqueProtocols().forEach(p -> sb.append("* ").append(p).append("\n"));

        return sb.toString();
    }

    private <K> java.util.List<Map.Entry<K, Long>> sortByValueDesc(Map<K, Long> map) {
        return map.entrySet().stream()
                .sorted(Map.Entry.<K, Long>comparingByValue(Comparator.reverseOrder()))
                .collect(Collectors.toList());
    }
}
