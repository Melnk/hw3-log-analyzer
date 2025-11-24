package academy;

import academy.format.AdocFormatter;
import academy.format.Formatter;
import academy.format.JsonFormatter;
import academy.format.MarkdownFormatter;
import academy.io.FileWriterImpl;
import academy.io.LogFileReader;
import academy.parse.LineParser;
import academy.stats.BasicStatsCollector;
import academy.stats.StatsCollector;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

@Command(name = "logstat", version = "1.0", mixinStandardHelpOptions = true)
public class Application implements Runnable {

    private static final Logger logger = LogManager.getLogger(Application.class);

    @Option(
            names = {"-p", "--path"},
            required = true,
            description = "Путь к логам (глоб или URL)")
    private List<String> logPaths;

    @Option(
            names = {"-o", "--output"},
            required = true,
            description = "Путь файла вывода")
    private String outputPath;

    @Option(
            names = {"-f", "--format"},
            required = true,
            description = "Формат отчёта: json | markdown | adoc")
    private String format;

    @Option(
            names = {"--strict"},
            description = "Строгий режим: ошибка на некорректную строку")
    private boolean strictMode;

    @Option(
            names = {"--from"},
            description = "Начальная дата для фильтрации (формат: yyyy-MM-dd'T'HH:mm:ss)")
    private String fromDate;

    @Option(
            names = {"--to"},
            description = "Конечная дата для фильтрации (формат: yyyy-MM-dd'T'HH:mm:ss)")
    private String toDate;

    public static void main(String[] args) {
        int exitCode = new CommandLine(new Application())
                .setCaseInsensitiveEnumValuesAllowed(true)
                .execute(args);
        System.exit(exitCode);
    }

    @Override
    public void run() {
        try {
            validateInput();

            if (Files.exists(Path.of(outputPath))) {
                throw new CommandLine.ParameterException(
                        new CommandLine(this), "Выходной файл уже существует: " + outputPath);
            }

            var reader = new LogFileReader();
            var parser = new LineParser();
            StatsCollector collector = new BasicStatsCollector();

            var files = reader.expandPaths(logPaths);

            for (var file : files) {
                logger.info("Чтение файла: {}", file);

                try (var lines = reader.read(file)) {
                    lines.forEach(line -> {
                        try {
                            var parsed = parser.parse(line, strictMode);
                            parsed.ifPresent(collector::consume);
                        } catch (Exception e) {
                            if (strictMode) {
                                throw new RuntimeException("Ошибка парсинга строки в строгом режиме: " + line, e);
                            }
                            // В не-строгом режиме просто пропускаем некорректные строки
                        }
                    });
                }
            }

            var stats = collector.build();

            // ИСПРАВЛЕНИЕ: Заменяем switch на if-else для избежания toLowerCase()
            Formatter formatter;
            String formatValue = format;
            if ("json".equalsIgnoreCase(formatValue)) {
                formatter = new JsonFormatter();
            } else if ("markdown".equalsIgnoreCase(formatValue) || "md".equalsIgnoreCase(formatValue)) {
                formatter = new MarkdownFormatter();
            } else if ("adoc".equalsIgnoreCase(formatValue)) {
                formatter = new AdocFormatter();
            } else {
                throw new IllegalArgumentException("Неподдерживаемый формат: " + format);
            }

            var content = formatter.format(stats);
            new FileWriterImpl().write(outputPath, content);

            logger.info("Отчёт сформирован: {}", outputPath);

        } catch (CommandLine.ParameterException e) {
            // Picocli сам обработает ParameterException с кодом 2
            throw e;
        } catch (IllegalArgumentException e) {
            // Для неподдерживаемых форматов и других аргументов
            throw new CommandLine.ParameterException(new CommandLine(this), e.getMessage());
        } catch (Exception e) {
            // Все остальные ошибки - код 1
            logger.error("Непредвиденная ошибка", e);
            throw new CommandLine.ExecutionException(new CommandLine(this), "Ошибка выполнения: " + e.getMessage(), e);
        }
    }

    private void validateInput() {

        DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");

        // Сохраняем результат парсинга в переменные
        LocalDateTime fromDateParsed = null;
        LocalDateTime toDateParsed = null;

        if (fromDate != null) {
            try {
                fromDateParsed = LocalDateTime.parse(fromDate, dateFormatter);
            } catch (DateTimeParseException e) {
                throw new CommandLine.ParameterException(
                        new CommandLine(this), "Неверный формат даты для --from: " + fromDate);
            }
        }

        if (toDate != null) {
            try {
                toDateParsed = LocalDateTime.parse(toDate, dateFormatter);
            } catch (DateTimeParseException e) {
                throw new CommandLine.ParameterException(
                        new CommandLine(this), "Неверный формат даты для --to: " + toDate);
            }
        }

        if (fromDate != null && toDate != null) {
            // Используем сохраненные переменные для сравнения
            if (fromDateParsed.isAfter(toDateParsed)) {
                throw new CommandLine.ParameterException(new CommandLine(this), "--from не может быть после --to");
            }
        }

        if (!format.equalsIgnoreCase("json")
                && !format.equalsIgnoreCase("markdown")
                && !format.equalsIgnoreCase("adoc")) {
            throw new CommandLine.ParameterException(
                    new CommandLine(this), "Формат должен быть json, markdown или adoc");
        }

        // Проверка выходного файла
        if (outputPath == null || outputPath.isBlank()) {
            throw new CommandLine.ParameterException(new CommandLine(this), "Укажите --output");
        }

        // ИСПРАВЛЕНИЕ: Заменяем toLowerCase() на endsWith с игнорированием регистра
        boolean hasValidExtension = hasValidExtension(outputPath);
        if (!hasValidExtension) {
            throw new CommandLine.ParameterException(
                    new CommandLine(this), "Неподдерживаемое расширение выходного файла");
        }

        // Проверка существования входных файлов
        for (String path : logPaths) {
            if (!path.contains("*") && !path.startsWith("http") && !Files.exists(Path.of(path))) {
                throw new CommandLine.ParameterException(new CommandLine(this), "Файл не найден: " + path);
            }
        }
    }

    private boolean hasValidExtension(String filename) {
        return endsWithIgnoreCase(filename, ".json")
                || endsWithIgnoreCase(filename, ".md")
                || endsWithIgnoreCase(filename, ".markdown")
                || endsWithIgnoreCase(filename, ".adoc");
    }

    // Вспомогательный метод для проверки окончания строки без учета регистра
    private boolean endsWithIgnoreCase(String str, String suffix) {
        if (str == null || suffix == null) {
            return false;
        }
        if (str.length() < suffix.length()) {
            return false;
        }
        return str.regionMatches(true, str.length() - suffix.length(), suffix, 0, suffix.length());
    }
}
