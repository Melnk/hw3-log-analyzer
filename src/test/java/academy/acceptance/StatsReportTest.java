package academy.acceptance;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import academy.Application;
import java.nio.file.Files;
import java.nio.file.Paths;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import picocli.CommandLine;

public class StatsReportTest {

    @BeforeEach
    void cleanup() {
        try {
            Files.deleteIfExists(Paths.get("target/test-output.json"));
            Files.deleteIfExists(Paths.get("target/test-output.md"));
            Files.deleteIfExists(Paths.get("target/test-output.adoc"));
            Files.deleteIfExists(Paths.get("target/test-output.ad"));
        } catch (Exception e) {
            // Игнорируем ошибки удаления
        }
    }

    @Test
    @DisplayName("Сохранение статистики в формате JSON")
    void jsonTest() {
        // Запускаем приложение с JSON форматом
        int exitCode = new CommandLine(new Application())
                .execute(
                        "--path",
                        "src/test/resources/sample.log",
                        "--format",
                        "json",
                        "--output",
                        "target/test-output.json");

        // Проверяем успешное завершение
        assertEquals(0, exitCode, "Приложение должно завершиться успешно");

        // Проверяем что файл создался и не пустой
        assertTrue(Files.exists(Paths.get("target/test-output.json")), "JSON файл должен быть создан");

        try {
            assertTrue(Files.size(Paths.get("target/test-output.json")) > 0, "JSON файл не должен быть пустым");
        } catch (Exception e) {
            fail("Ошибка при проверке размера файла: " + e.getMessage());
        }
    }

    @Test
    @DisplayName("Сохранение статистики в формате MARKDOWN")
    void markdownTest() {
        // Запускаем приложение с Markdown форматом
        int exitCode = new CommandLine(new Application())
                .execute(
                        "--path",
                        "src/test/resources/sample.log",
                        "--format",
                        "markdown",
                        "--output",
                        "target/test-output.md");

        // Проверяем успешное завершение
        assertEquals(0, exitCode, "Приложение должно завершиться успешно");

        // Проверяем что файл создался и не пустой
        assertTrue(Files.exists(Paths.get("target/test-output.md")), "Markdown файл должен быть создан");

        try {
            assertTrue(Files.size(Paths.get("target/test-output.md")) > 0, "Markdown файл не должен быть пустым");
        } catch (Exception e) {
            fail("Ошибка при проверке размера файла: " + e.getMessage());
        }
    }

    @Test
    @DisplayName("Сохранение статистики в формате ADOC")
    void adocTest() {
        // Запускаем приложение с AsciiDoc форматом
        int exitCode = new CommandLine(new Application())
                .execute(
                        "--path",
                        "src/test/resources/sample.log",
                        "--format",
                        "adoc",
                        "--output",
                        "target/test-output.adoc");

        // Проверяем успешное завершение
        assertEquals(0, exitCode, "Приложение должно завершиться успешно");

        // Проверяем что файл создался и не пустой
        assertTrue(Files.exists(Paths.get("target/test-output.adoc")), "AsciiDoc файл должен быть создан");

        try {
            assertTrue(Files.size(Paths.get("target/test-output.adoc")) > 0, "AsciiDoc файл не должен быть пустым");
        } catch (Exception e) {
            fail("Ошибка при проверке размера файла: " + e.getMessage());
        }
    }

    @Test
    @DisplayName("Сохранение статистики в строгом режиме")
    void strictModeTest() {
        // Запускаем приложение в строгом режиме
        int exitCode = new CommandLine(new Application())
                .execute(
                        "--path",
                        "src/test/resources/sample.log",
                        "--format",
                        "json",
                        "--output",
                        "target/test-output.json",
                        "--strict");

        // Проверяем успешное завершение
        assertEquals(0, exitCode, "Приложение должно завершиться успешно в строгом режиме");

        // Проверяем что файл создался
        assertTrue(Files.exists(Paths.get("target/test-output.json")), "Файл должен быть создан в строгом режиме");
    }

    // Вспомогательный метод для fail
    private void fail(String message) {
        throw new AssertionError(message);
    }
}
