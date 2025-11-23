package academy.parse;

import academy.model.LogEntry;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class LineParser {

    private static final Pattern LOG_PATTERN = Pattern.compile(
            "^(?<ip>\\S+) \\S+ \\S+ \\[(?<date>[^\\]]+)] " + "\"(?<method>\\S+) (?<path>\\S+) (?<protocol>\\S+)\" "
                    + "(?<status>\\d{3}) (?<bytes>\\d+) "
                    + "\"(?<referrer>[^\"]*)\" \"(?<agent>[^\"]*)\"$");

    // Locale.ENGLISH для корректного парсинга английских месяцев
    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("dd/MMM/yyyy:HH:mm:ss Z", Locale.ENGLISH);

    public Optional<LogEntry> parse(String line, boolean strict) {
        Matcher matcher = LOG_PATTERN.matcher(line);

        if (!matcher.matches()) {
            if (strict) throw new RuntimeException("Bad log line: " + line);
            return Optional.empty();
        }

        var datetime = LocalDateTime.parse(matcher.group("date"), DATE_FORMAT);

        return Optional.of(new LogEntry(
                matcher.group("ip"),
                datetime,
                matcher.group("method"),
                matcher.group("path"),
                matcher.group("protocol"),
                Integer.parseInt(matcher.group("status")),
                Long.parseLong(matcher.group("bytes")),
                matcher.group("agent"),
                matcher.group("referrer")));
    }
}
