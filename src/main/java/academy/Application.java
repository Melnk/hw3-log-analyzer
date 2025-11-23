package academy;

import academy.io.LogFileReader;
import academy.io.FileWriterImpl;
import academy.model.LogEntry;
import academy.parse.LineParser;
import academy.stats.BasicStatsCollector;
import academy.stats.StatsCollector;
import academy.format.Formatter;
import academy.format.JsonFormatter;
import academy.format.MarkdownFormatter;
import academy.format.AdocFormatter;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

@Command(name = "logstat", version = "1.0", mixinStandardHelpOptions = true)
public class Application implements Runnable {

    private static final Logger logger = LogManager.getLogger(Application.class);

    @Option(names = {"-p", "--path"}, required = true, description = "Путь к логам (глоб или URL)")
    private List<String> logPaths;

    @Option(names = {"-o", "--output"}, required = true, description = "Путь файла вывода")
    private String outputPath;

    @Option(names = {"-f", "--format"}, required = true, description = "Формат отчёта: json | markdown | adoc")
    private String format;

    @Option(names = {"--strict"}, description = "Строгий режим: ошибка на некорректную строку")
    private boolean strictMode;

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

            Formatter formatter = switch (format.toLowerCase()) {
                case "json" -> new JsonFormatter();
                case "markdown", "md" -> new MarkdownFormatter();
                case "adoc" -> new AdocFormatter(); // доп. формат
                default -> throw new IllegalArgumentException("Неподдерживаемый формат: " + format);
            };

            var content = formatter.format(stats);
            new FileWriterImpl().write(outputPath, content);

            logger.info("✔ Отчёт сформирован: {}", outputPath);

            System.exit(0);

        } catch (CommandLine.ParameterException e) {
            logger.error("Неверные параметры: {}", e.getMessage());
            System.exit(2);
        } catch (Exception e) {
            logger.error("Непредвиденная ошибка", e);
            System.exit(1);
        }
    }

    private void validateInput() {
        if (!format.equalsIgnoreCase("json") &&
            !format.equalsIgnoreCase("markdown") &&
            !format.equalsIgnoreCase("adoc")) {
            throw new CommandLine.ParameterException(
                new CommandLine(this),
                "Формат должен быть json, markdown или adoc"
            );
        }

        if (outputPath == null || outputPath.isBlank()) {
            throw new CommandLine.ParameterException(
                new CommandLine(this),
                "Укажите --output"
            );
        }

        Path outPath = Path.of(outputPath);

        if (Files.exists(outPath)) {
            throw new CommandLine.ParameterException(
                new CommandLine(this),
                "Файл уже существует: " + outputPath
            );
        }

        // Проверка расширения
        String expectedExt = switch (format.toLowerCase()) {
            case "json" -> ".json";
            case "markdown" -> ".md";
            case "adoc" -> ".ad";
            default -> "";
        };
        if (!outputPath.toLowerCase().endsWith(expectedExt)) {
            throw new CommandLine.ParameterException(
                new CommandLine(this),
                "Расширение файла не соответствует формату " + format
            );
        }

        // Проверка существования входных файлов
        for (String path : logPaths) {
            if (!path.contains("*") && !Files.exists(Path.of(path))) {
                throw new CommandLine.ParameterException(
                    new CommandLine(this),
                    "Файл не найден: " + path
                );
            }
        }
    }
}
