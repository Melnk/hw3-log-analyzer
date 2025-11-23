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

public class StatsCalculationTest {

    @BeforeEach
    void cleanup() {
        try {
            Files.deleteIfExists(Paths.get("target/stats-result.json"));
            Files.deleteIfExists(Paths.get("target/stats-result.md"));
            Files.deleteIfExists(Paths.get("target/stats-result.adoc"));
        } catch (Exception e) {
            // Игнорируем ошибки удаления
        }
    }

    @Test
    @DisplayName("Расчет статистики на основании локального log-файла")
    void happyPathTest() {
        // Запускаем приложение с локальным log-файлом
        int exitCode = new CommandLine(new Application())
                .execute(
                        "--path",
                        "src/test/resources/sample.log",
                        "--format",
                        "json",
                        "--output",
                        "target/stats-result.json");

        // Проверяем успешное завершение
        assertEquals(0, exitCode, "Приложение должно успешно обработать локальный файл");

        // Проверяем что статистический отчет создан
        assertTrue(Files.exists(Paths.get("target/stats-result.json")), "Статистический отчет должен быть создан");

        try {
            // Проверяем что файл не пустой и содержит данные
            long fileSize = Files.size(Paths.get("target/stats-result.json"));
            assertTrue(fileSize > 0, "Отчет статистики не должен быть пустым");
            assertTrue(fileSize > 100, "Отчет должен содержать значительный объем данных");

            // Дополнительно можно проверить содержимое файла
            String content = Files.readString(Paths.get("target/stats-result.json"));
            assertTrue(content.contains("totalRequests"), "Должна быть общая статистика запросов");
            assertTrue(content.contains("requestsByStatus"), "Должна быть статистика по статусам");
            assertTrue(content.contains("requestsByPath"), "Должна быть статистика по путям");

        } catch (Exception e) {
            fail("Ошибка при проверке статистического отчета: " + e.getMessage());
        }
    }

    private void fail(String message) {
        throw new AssertionError(message);
    }
}
