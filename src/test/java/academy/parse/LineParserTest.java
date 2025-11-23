package academy.parse;

import static org.junit.jupiter.api.Assertions.*;

import academy.model.LogEntry;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class LineParserTest {

    @Test
    void parseValidLine() {
        String line =
                "93.180.71.3 - - [17/May/2015:08:05:32 +0000] \"GET /downloads/product_1 HTTP/1.1\" 304 0 \"-\" \"Agent\"";
        LineParser parser = new LineParser();
        Optional<LogEntry> result = parser.parse(line, true);
        assertTrue(result.isPresent());
        assertEquals("/downloads/product_1", result.get().path());
        assertEquals(304, result.get().status());
    }

    @Test
    void parseInvalidLineStrict() {
        String line = "bad log line";
        LineParser parser = new LineParser();
        assertThrows(RuntimeException.class, () -> parser.parse(line, true));
    }

    @Test
    void parseInvalidLineNonStrict() {
        String line = "bad log line";
        LineParser parser = new LineParser();
        Optional<LogEntry> result = parser.parse(line, false);
        assertTrue(result.isEmpty());
    }
}
