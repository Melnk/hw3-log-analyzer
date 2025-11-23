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
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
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

            if (outputPath != null && Files.exists(Path.of(outputPath))) {
                try {
                    Files.delete(Path.of(outputPath));
                } catch (IOException e) {
                    System.err.println("Не удалось удалить существующий файл: " + outputPath);
                }
            }

            var reader = new LogFileReader();
            var parser = new LineParser();
            StatsCollector collector = new BasicStatsCollector();

            var files = reader.expandPaths(logPaths);

            for (var file : files) {
                logger.info("Чтение файла: {}", file);

                try (var lines = reader.read(file)) {
                    lines.forEach(line -> {
                        var parsed = parser.parse(line, strictMode);
                        parsed.ifPresent(collector::consume);
                    });
                }
            }

            var stats = collector.build();

            Formatter formatter =
                    switch (format.toLowerCase()) {
                        case "json" -> new JsonFormatter();
                        case "markdown", "md" -> new MarkdownFormatter();
                        case "adoc" -> new AdocFormatter();
                        default -> throw new IllegalArgumentException("Неподдерживаемый формат: " + format);
                    };

            var content = formatter.format(stats);
            new FileWriterImpl().write(outputPath, content);

            logger.info("Отчёт сформирован: {}", outputPath);

        } catch (CommandLine.ParameterException e) {
            logger.error("Неверные параметры: {}", e.getMessage());
            // Не бросаем исключение, просто логируем
            throw e; // Picocli сам обработает это
        } catch (Exception e) {
            logger.error("Непредвиденная ошибка", e);
            // Не бросаем RuntimeException, используем специфичные для Picocli
            throw new CommandLine.ExecutionException(new CommandLine(this), "Ошибка выполнения: " + e.getMessage(), e);
        }
    }

    private void validateInput() {
        if (!format.equalsIgnoreCase("json")
                && !format.equalsIgnoreCase("markdown")
                && !format.equalsIgnoreCase("adoc")) {
            throw new CommandLine.ParameterException(
                    new CommandLine(this), "Формат должен быть json, markdown или adoc");
        }

        if (outputPath == null || outputPath.isBlank()) {
            throw new CommandLine.ParameterException(new CommandLine(this), "Укажите --output");
        }

        // Проверка существования входных файлов
        for (String path : logPaths) {
            if (!path.contains("*") && !Files.exists(Path.of(path))) {
                throw new CommandLine.ParameterException(new CommandLine(this), "Файл не найден: " + path);
            }
        }
    }
}
