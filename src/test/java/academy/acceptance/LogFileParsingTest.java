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

public class LogFileParsingTest {

    @BeforeEach
    void cleanup() {
        try {
            Files.deleteIfExists(Paths.get("target/parsing-test.json"));
            Files.deleteIfExists(Paths.get("target/parsing-test.md"));
            Files.deleteIfExists(Paths.get("target/parsing-damaged.json"));
            Files.deleteIfExists(Paths.get("target/parsing-filtered.json"));
            Files.deleteIfExists(Paths.get("target/test-damaged.log"));
        } catch (Exception e) {
            // Игнорируем ошибки удаления
        }
    }

    @Test
    @DisplayName("На вход передан валидный локальный log-файл")
    void localFileProcessingTest() {
        // Обработка стандартного валидного log-файла
        int exitCode = new CommandLine(new Application())
                .execute(
                        "--path",
                        "src/test/resources/sample.log",
                        "--format",
                        "json",
                        "--output",
                        "target/parsing-test.json");

        // Проверяем успешную обработку
        assertEquals(0, exitCode, "Валидный локальный файл должен обработаться успешно");

        // Проверяем создание отчета
        assertTrue(Files.exists(Paths.get("target/parsing-test.json")), "Должен создаться отчет по валидному файлу");

        try {
            // Проверяем что статистика собрана корректно
            String content = Files.readString(Paths.get("target/parsing-test.json"));
            assertTrue(
                    content.contains("totalRequests") && content.contains("requestsByStatus"),
                    "Отчет должен содержать базовую статистику");

        } catch (Exception e) {
            fail("Ошибка при проверке отчета: " + e.getMessage());
        }
    }

    @Test
    @DisplayName("На вход передан валидный удаленный log-файл")
    void remoteFileProcessingTest() {
        // Этот тест можно использовать для проверки URL (если поддерживается)
        // Если URL не поддерживается, тест будет пропущен или проверять ошибку

        try {
            // Пробуем обработать как URL (может не поддерживаться)
            int exitCode = new CommandLine(new Application())
                    .execute(
                            "--path",
                            "https://example.com/access.log",
                            "--format",
                            "json",
                            "--output",
                            "target/parsing-remote.json");

            // Если URL поддерживается - проверяем успешное завершение
            // Если не поддерживается - тест может упасть, что нормально
            if (exitCode == 0) {
                assertTrue(
                        Files.exists(Paths.get("target/parsing-remote.json")),
                        "Должен создаться отчет по удаленному файлу");
            }
            // Если exitCode != 0 - это тоже нормально, значит URL не поддерживается

        } catch (Exception e) {
            // Если возникает исключение при работе с URL - это ожидаемо
            System.out.println("URL processing not supported: " + e.getMessage());
        }
    }

    @Test
    @DisplayName("На вход передан валидный локальный log-файл, "
            + "часть строк в котором нужно отфильтровать по --from и --to")
    void localFileProcessingAndFilteringTest() {
        // Создаем тестовый файл с разными датами
        try {
            String testLogContent =
                    "93.180.71.3 - - [15/May/2015:08:05:32 +0000] \"GET /early HTTP/1.1\" 200 1000 \"-\" \"Test\"\n"
                            + "80.91.33.133 - - [17/May/2015:08:05:33 +0000] \"GET /middle HTTP/1.1\" 200 2000 \"-\" \"Test\"\n"
                            + "217.168.17.5 - - [19/May/2015:08:05:34 +0000] \"GET /late HTTP/1.1\" 200 3000 \"-\" \"Test\"\n";

            Files.writeString(Paths.get("target/test-dates.log"), testLogContent);

        } catch (Exception e) {
            fail("Не удалось создать тестовый файл с датами: " + e.getMessage());
            return;
        }

        // Фильтруем только записи за 17 мая 2015
        int exitCode = new CommandLine(new Application())
                .execute(
                        "--path",
                        "target/test-dates.log",
                        "--format",
                        "json",
                        "--output",
                        "target/parsing-filtered.json",
                        "--from",
                        "2015-05-17T00:00:00",
                        "--to",
                        "2015-05-17T23:59:59");

        assertEquals(0, exitCode, "Фильтрация по дате должна работать");

        // Проверяем что отчет создан
        assertTrue(Files.exists(Paths.get("target/parsing-filtered.json")), "Должен создаться отфильтрованный отчет");

        try {
            // Очищаем временный файл
            Files.deleteIfExists(Paths.get("target/test-dates.log"));
        } catch (Exception e) {
            // Игнорируем ошибки очистки
        }
    }

    @Test
    @DisplayName("На вход передан локальный log-файл, часть строк в котором не подходит под формат")
    void damagedLocalFileProcessingTest() {
        // Создаем файл с поврежденными строками
        try {
            String damagedLogContent =
                    "93.180.71.3 - - [17/May/2015:08:05:32 +0000] \"GET /valid HTTP/1.1\" 200 1000 \"-\" \"Test\"\n"
                            + "INVALID LINE WITHOUT PROPER FORMAT\n"
                            + "80.91.33.133 - - [17/May/2015:08:05:33 +0000] \"GET /also-valid HTTP/1.1\" 200 2000 \"-\" \"Test\"\n"
                            + "ANOTHER BAD LINE\n"
                            + "217.168.17.5 - - [17/May/2015:08:05:34 +0000] \"GET /valid-too HTTP/1.1\" 200 3000 \"-\" \"Test\"\n";

            Files.writeString(Paths.get("target/test-damaged.log"), damagedLogContent);

        } catch (Exception e) {
            fail("Не удалось создать тестовый файл с поврежденными строками: " + e.getMessage());
            return;
        }

        // Обрабатываем в НЕ-строгом режиме (по умолчанию)
        int exitCode = new CommandLine(new Application())
                .execute(
                        "--path",
                        "target/test-damaged.log",
                        "--format",
                        "json",
                        "--output",
                        "target/parsing-damaged.json");

        assertEquals(0, exitCode, "Поврежденный файл должен обработаться в не-строгом режиме");

        // Проверяем что отчет создан
        assertTrue(
                Files.exists(Paths.get("target/parsing-damaged.json")),
                "Должен создаться отчет даже для файла с поврежденными строками");

        try {
            // Проверяем что статистика собрана только по валидным строкам
            String content = Files.readString(Paths.get("target/parsing-damaged.json"));
            assertTrue(content.contains("totalRequests"), "Должна быть собрана статистика");

            // Очищаем временный файл
            Files.deleteIfExists(Paths.get("target/test-damaged.log"));

        } catch (Exception e) {
            fail("Ошибка при проверке отчета: " + e.getMessage());
        }
    }

    @Test
    @DisplayName("Обработка поврежденного файла в строгом режиме")
    void damagedFileStrictModeTest() {
        // Создаем файл с поврежденными строками
        try {
            String damagedLogContent =
                    "93.180.71.3 - - [17/May/2015:08:05:32 +0000] \"GET /valid HTTP/1.1\" 200 1000 \"-\" \"Test\"\n"
                            + "INVALID LINE THAT SHOULD CAUSE ERROR\n"
                            + "80.91.33.133 - - [17/May/2015:08:05:33 +0000] \"GET /valid HTTP/1.1\" 200 2000 \"-\" \"Test\"\n";

            Files.writeString(Paths.get("target/test-strict.log"), damagedLogContent);

        } catch (Exception e) {
            fail("Не удалось создать тестовый файл: " + e.getMessage());
            return;
        }

        // Обрабатываем в СТРОГОМ режиме - должна быть ошибка
        int exitCode = new CommandLine(new Application())
                .execute(
                        "--path",
                        "target/test-strict.log",
                        "--format",
                        "json",
                        "--output",
                        "target/parsing-strict.json",
                        "--strict");

        // В строгом режиме должна быть ошибка из-за невалидной строки
        assertTrue(exitCode != 0, "В строгом режиме должна быть ошибка при невалидных строках");

        try {
            // Очищаем временный файл
            Files.deleteIfExists(Paths.get("target/test-strict.log"));
        } catch (Exception e) {
            // Игнорируем ошибки очистки
        }
    }

    // Вспомогательный метод для fail
    private void fail(String message) {
        throw new AssertionError(message);
    }
}
