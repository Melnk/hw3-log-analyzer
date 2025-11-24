package academy;

import academy.format.*;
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

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");

    private final Logger logger = LogManager.getLogger(Application.class);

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
            description = "Формат: json | markdown | adoc")
    private String format;

    @Option(
            names = {"--strict"},
            description = "Строгий режим")
    private boolean strictMode;

    @Option(
            names = {"--from"},
            description = "Начальная дата (yyyy-MM-dd'T'HH:mm:ss)")
    private String fromDate;

    @Option(
            names = {"--to"},
            description = "Конечная дата (yyyy-MM-dd'T'HH:mm:ss)")
    private String toDate;

    @Override
    public void run() {
        try {
            validateInput(); // <-- Валидация теперь в самом начале

            if (Files.exists(Path.of(outputPath))) {
                throw new CommandLine.ParameterException(
                        new CommandLine(this), "Выходной файл уже существует: " + outputPath);
            }

            StatsCollector collector = new BasicStatsCollector();
            var parser = new LineParser();
            var reader = new LogFileReader();

            var files = reader.expandPaths(logPaths);

            for (var file : files) {
                logger.info("Чтение файла: {}", file);

                try (var lines = reader.read(file)) {
                    lines.forEach(line -> {
                        try {
                            var parsed = parser.parse(line, strictMode);
                            parsed.ifPresent(entry -> {
                                if (isInRange(entry.timestamp())) {
                                    collector.consume(entry);
                                }
                            });
                        } catch (Exception e) {
                            if (strictMode)
                                throw new RuntimeException("Ошибка парсинга строки в строгом режиме: " + line, e);
                        }
                    });
                }
            }

            var stats = collector.build();
            Formatter formatter = createFormatter(format);
            var content = formatter.format(stats);

            new FileWriterImpl().write(outputPath, content);

            logger.info("Отчёт сформирован: {}", outputPath);

        } catch (Exception e) {
            logger.error("Ошибка выполнения", e);
            throw new CommandLine.ExecutionException(new CommandLine(this), "Ошибка выполнения: " + e.getMessage(), e);
        }
    }

    private Formatter createFormatter(String f) {
        return switch (f.toLowerCase()) {
            case "json" -> new JsonFormatter();
            case "markdown", "md" -> new MarkdownFormatter();
            case "adoc" -> new AdocFormatter();
            default -> throw new CommandLine.ParameterException(new CommandLine(this), "Неподдерживаемый формат: " + f);
        };
    }

    private boolean isInRange(LocalDateTime ts) {
        LocalDateTime from = parseDateOrNull(fromDate);
        LocalDateTime to = parseDateOrNull(toDate);

        if (from != null && ts.isBefore(from)) return false;
        if (to != null && ts.isAfter(to)) return false;
        return true;
    }

    private LocalDateTime parseDateOrNull(String s) {
        if (s == null) return null;
        return LocalDateTime.parse(s, DATE_FORMAT);
    }

    private void validateInput() {
        if (!hasValidExtension(outputPath)) {
            throw new CommandLine.ParameterException(
                    new CommandLine(this), "Неподдерживаемое расширение выходного файла");
        }

        // Проверка дат
        LocalDateTime fromParsed = null;
        LocalDateTime toParsed = null;

        if (fromDate != null) {
            try {
                fromParsed = LocalDateTime.parse(fromDate, DATE_FORMAT);
            } catch (DateTimeParseException e) {
                throw new CommandLine.ParameterException(new CommandLine(this), "Неверный формат даты --from");
            }
        }

        if (toDate != null) {
            try {
                toParsed = LocalDateTime.parse(toDate, DATE_FORMAT);
            } catch (DateTimeParseException e) {
                throw new CommandLine.ParameterException(new CommandLine(this), "Неверный формат даты --to");
            }
        }

        if (fromParsed != null && toParsed != null && fromParsed.isAfter(toParsed)) {
            throw new CommandLine.ParameterException(new CommandLine(this), "--from не может быть позже --to");
        }

        // Проверка входных файлов
        for (String path : logPaths) {
            if (!path.contains("*") && !path.startsWith("http")) {
                if (!Files.exists(Path.of(path))) {
                    throw new CommandLine.ParameterException(new CommandLine(this), "Файл не найден: " + path);
                }
                if (!isValidLogExtension(path)) {
                    throw new CommandLine.ParameterException(
                            new CommandLine(this), "Неподдерживаемый формат входного файла: " + path);
                }
            }
        }
    }

    private boolean isValidLogExtension(String filename) {
        return endsWithIgnoreCase(filename, ".log")
                || endsWithIgnoreCase(filename, ".txt")
                || endsWithIgnoreCase(filename, ".gz");
    }

    private boolean hasValidExtension(String filename) {
        return endsWithIgnoreCase(filename, ".json")
                || endsWithIgnoreCase(filename, ".md")
                || endsWithIgnoreCase(filename, ".markdown")
                || endsWithIgnoreCase(filename, ".adoc");
    }

    private boolean endsWithIgnoreCase(String str, String suffix) {
        return str.toLowerCase().endsWith(suffix.toLowerCase());
    }
}
