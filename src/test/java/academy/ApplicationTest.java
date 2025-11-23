package academy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Paths;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import picocli.CommandLine;

public class ApplicationTest {

    @BeforeEach
    void cleanup() {
        try {
            Files.deleteIfExists(Paths.get("target/test-output.json"));
        } catch (Exception e) {
            // Игнорируем ошибки удаления
        }
    }

    @Test
    @DisplayName("Базовая проверка работоспособности программы")
    void happyPathTest() {
        int exitCode = new CommandLine(new Application())
                .execute(
                        "--path",
                        "src/test/resources/sample.log",
                        "--format",
                        "json",
                        "--output",
                        "target/test-output.json");

        assertEquals(0, exitCode);

        assertTrue(Files.exists(Paths.get("target/test-output.json")));
    }
}
