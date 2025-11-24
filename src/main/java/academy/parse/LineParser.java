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

    private static final Pattern LOG_PATTERN = Pattern.compile(
        "^(?<ip>\\S+) \\S+ \\S+ \\[(?<date>[^\\]]+)\\] "
            + "\"(?<method>\\S+) (?<path>\\S+) (?<protocol>\\S+)\" "
            + "(?<status>\\d{3}) (?<bytes>[\\d-]+) "
            + "\"(?<referrer>[^\"]*)\" \"(?<agent>[^\"]*)\"$");

    private static final DateTimeFormatter DATE_FORMAT =
        DateTimeFormatter.ofPattern("dd/MMM/yyyy:HH:mm:ss Z", Locale.ENGLISH);

    public Optional<LogEntry> parse(String line, boolean strict) {
        if (line == null || line.isBlank()) {
            if (strict) throw new RuntimeException("Пустая строка");
            return Optional.empty();
        }

        Matcher m = LOG_PATTERN.matcher(line);
        if (!m.matches()) {
            if (strict) throw new RuntimeException("Некорректная строка: " + line);
            return Optional.empty();
        }

        try {
            ZonedDateTime zdt = ZonedDateTime.parse(m.group("date"), DATE_FORMAT);
            LocalDateTime ts = zdt.toLocalDateTime();

            long bytes = "-".equals(m.group("bytes")) ? 0 : Long.parseLong(m.group("bytes"));

            return Optional.of(new LogEntry(
                m.group("ip"),
                ts,
                m.group("method"),
                m.group("path"),
                m.group("protocol"),
                Integer.parseInt(m.group("status")),
                bytes,
                m.group("agent"),
                m.group("referrer")
            ));

        } catch (Exception e) {
            if (strict) throw new RuntimeException("Ошибка парсинга строки: " + line, e);
            return Optional.empty();
        }
    }
}
