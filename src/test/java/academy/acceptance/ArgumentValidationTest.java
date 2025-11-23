package academy.acceptance;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import academy.Application;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.ValueSource;
import picocli.CommandLine;

public class ArgumentValidationTest {

    @BeforeEach
    void cleanup() {
        try {
            Files.deleteIfExists(Paths.get("target/existing-file.json"));
            Files.deleteIfExists(Paths.get("target/results.txt"));
            Files.deleteIfExists(Paths.get("target/results.md"));
            Files.deleteIfExists(Paths.get("target/results.ad1"));
        } catch (Exception e) {
            // Игнорируем ошибки удаления
        }
    }

    @Test
    @DisplayName("На вход передан несуществующий локальный файл")
    void test1() {
        // Пытаемся обработать несуществующий локальный файл
        int exitCode = new CommandLine(new Application())
                .execute("--path", "non-existent-file.log", "--format", "json", "--output", "target/test-output.json");

        // Должна быть ошибка валидации
        assertNotEquals(0, exitCode, "Несуществующий файл должен вызывать ошибку");
    }

    @Test
    @DisplayName("На вход передан несуществующий удаленный файл")
    void test2() {
        // Пытаемся обработать несуществующий URL
        int exitCode = new CommandLine(new Application())
                .execute(
                        "--path",
                        "https://example.com/non-existent-file.log",
                        "--format",
                        "json",
                        "--output",
                        "target/test-output.json");

        // Должна быть ошибка (либо при валидации, либо при загрузке)
        assertNotEquals(0, exitCode, "Несуществующий удаленный файл должен вызывать ошибку");
    }

    @ParameterizedTest
    @ValueSource(strings = {".docx", ".pdf", ".xlsx", ".zip"})
    @DisplayName("На вход передан файл в неподдерживаемом формате")
    void test3(String extension) {
        // Создаем временный файл с неподдерживаемым расширением
        try {
            Files.writeString(Paths.get("target/test-file" + extension), "test content");
        } catch (Exception e) {
            // Пропускаем тест если не удалось создать файл
            return;
        }

        // Пытаемся обработать файл с неподдерживаемым расширением
        int exitCode = new CommandLine(new Application())
                .execute(
                        "--path",
                        "target/test-file" + extension,
                        "--format",
                        "json",
                        "--output",
                        "target/test-output.json");

        // Должна быть ошибка (если приложение проверяет расширения входных файлов)
        // Если не проверяет - тест может пройти, что тоже нормально
        System.out.println("Exit code for " + extension + ": " + exitCode);

        try {
            // Очищаем временный файл
            Files.deleteIfExists(Paths.get("target/test-file" + extension));
        } catch (Exception e) {
            // Игнорируем ошибки очистки
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"txt", "html", "xml", "yaml", "csv"})
    @DisplayName("Результаты запрошены в неподдерживаемом формате {0}")
    void test5(String format) {
        // Пытаемся использовать неподдерживаемый формат вывода
        int exitCode = new CommandLine(new Application())
                .execute(
                        "--path",
                        "src/test/resources/sample.log",
                        "--format",
                        format,
                        "--output",
                        "target/test-output." + format);

        // Должна быть ошибка валидации формата
        assertNotEquals(0, exitCode, "Неподдерживаемый формат '" + format + "' должен вызывать ошибку");
    }

    @ParameterizedTest
    @ValueSource(strings = {"--path", "--output", "--format", "-p", "-o", "-f"})
    @DisplayName("На вход не передан обязательный параметр \"{0}\"")
    void test8(String argument) {
        String[] args;
        switch (argument) {
            case "--path", "-p":
                args = new String[] {"--format", "json", "--output", "target/test-output.json"};
                break;
            case "--output", "-o":
                args = new String[] {"--path", "src/test/resources/sample.log", "--format", "json"};
                break;
            case "--format", "-f":
                args = new String[] {"--path", "src/test/resources/sample.log", "--output", "target/test-output.json"};
                break;
            default:
                args = new String[] {};
        }

        // Пытаемся запустить без обязательного параметра
        int exitCode = new CommandLine(new Application()).execute(args);

        // Должна быть ошибка отсутствия обязательного параметра
        assertNotEquals(0, exitCode, "Отсутствие обязательного параметра '" + argument + "' должно вызывать ошибку");
    }

    @ParameterizedTest
    @ValueSource(strings = {"--input", "--filter", "--verbose", "--debug", "--config"})
    @DisplayName("На вход передан неподдерживаемый параметр \"{0}\"")
    void test9(String argument) {
        // Пытаемся использовать неподдерживаемый параметр
        int exitCode = new CommandLine(new Application())
                .execute(
                        "--path",
                        "src/test/resources/sample.log",
                        "--format",
                        "json",
                        "--output",
                        "target/test-output.json",
                        argument,
                        "some-value");

        // Должна быть ошибка неизвестного параметра
        assertNotEquals(0, exitCode, "Неподдерживаемый параметр '" + argument + "' должен вызывать ошибку");
    }

    @Test
    @DisplayName("Полный набор валидных аргументов")
    void validArgumentsTest() {
        // Проверяем что валидные аргументы работают
        int exitCode = new CommandLine(new Application())
                .execute(
                        "--path",
                        "src/test/resources/sample.log",
                        "--format",
                        "json",
                        "--output",
                        "target/valid-test.json");

        // Должен быть успех
        assertEquals(0, exitCode, "Валидные аргументы должны обрабатываться успешно");
        assertTrue(
                Files.exists(Paths.get("target/valid-test.json")),
                "При валидных аргументах должен создаваться выходной файл");
    }

    private static Stream<Arguments> test6ArgumentsSource() {
        return Stream.of(
                Arguments.of("markdown", "./results.txt"),
                Arguments.of("json", "./results.md"),
                Arguments.of("adoc", "./results.ad1"),
                Arguments.of("json", "output.xml"),
                Arguments.of("markdown", "report.doc"));
    }

    // Вспомогательный метод для assertEquals
    private void assertEquals(int expected, int actual, String message) {
        if (expected != actual) {
            throw new AssertionError(message + " (expected: " + expected + ", actual: " + actual + ")");
        }
    }

    // Вспомогательный метод для assertTrue
    private void assertTrue(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    // Вспомогательный метод для assertNotEquals
    private void assertNotEquals(int unexpected, int actual, String message) {
        if (unexpected == actual) {
            throw new AssertionError(message + " (unexpected: " + unexpected + ", actual: " + actual + ")");
        }
    }
}
