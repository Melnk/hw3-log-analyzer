package academy.parse;

import academy.model.LogEntry;
import java.time.LocalDateTime;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class LineParser {
    // Основной паттерн для стандартного формата логов
    private static final Pattern LOG_PATTERN = Pattern.compile("^(?<ip>\\S+) \\S+ \\S+ \\[(?<date>[^\\]]+)\\] "
            + "\"(?<method>\\S+) (?<path>[^\\s\"]+) (?<protocol>\\S+)\" "
            + "(?<status>\\d{3}) (?<bytes>\\d+|-) "
            + "\"(?<referrer>[^\"]*)\" \"(?<agent>[^\"]*)\"$");

    // Fallback паттерн для строк с пробелами в пути
    private static final Pattern FALLBACK_PATTERN = Pattern.compile(
            "^(?<ip>\\S+) \\S+ \\S+ \\[(?<date>[^\\]]+)\\] " + "\"(?<method>\\S+) (?<path>[^\"]+) (?<protocol>\\S+)\" "
                    + "(?<status>\\d{3}) (?<bytes>\\d+|-) "
                    + "\"(?<referrer>[^\"]*)\" \"(?<agent>[^\"]*)\"$");

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("dd/MMM/yyyy:HH:mm:ss Z", Locale.ENGLISH);

    public Optional<LogEntry> parse(String line, boolean strict) {
        if (line == null || line.trim().isEmpty()) {
            if (strict) throw new RuntimeException("Пустая строка лога");
            return Optional.empty();
        }

        line = line.trim();

        Matcher matcher = LOG_PATTERN.matcher(line);
        if (!matcher.matches()) {
            // Пробуем fallback паттерн для строк с пробелами в пути
            matcher = FALLBACK_PATTERN.matcher(line);
            if (!matcher.matches()) {
                if (strict) throw new RuntimeException("Некорректный формат строки лога: " + line);
                return Optional.empty();
            }
        }

        try {
            String dateStr = matcher.group("date");
            // Нормализуем пробелы в часовом поясе
            dateStr = dateStr.replaceAll("\\s+", " ");

            ZonedDateTime zdt = ZonedDateTime.parse(dateStr, DATE_FORMAT);
            LocalDateTime datetime = zdt.toLocalDateTime();

            int status = Integer.parseInt(matcher.group("status"));

            String bytesStr = matcher.group("bytes");
            long bytes = bytesStr.equals("-") ? 0 : Long.parseLong(bytesStr);

            String path = matcher.group("path").trim();

            return Optional.of(new LogEntry(
                    matcher.group("ip"),
                    datetime,
                    matcher.group("method"),
                    path,
                    matcher.group("protocol"),
                    status,
                    bytes,
                    matcher.group("agent"),
                    matcher.group("referrer")));

        } catch (DateTimeParseException e) {
            if (strict) throw new RuntimeException("Ошибка парсинга даты: " + matcher.group("date"), e);
            return Optional.empty();
        } catch (NumberFormatException e) {
            if (strict) throw new RuntimeException("Ошибка парсинга чисел в строке: " + line, e);
            return Optional.empty();
        } catch (Exception e) {
            if (strict) throw new RuntimeException("Ошибка парсинга строки: " + line, e);
            return Optional.empty();
        }
    }
}
