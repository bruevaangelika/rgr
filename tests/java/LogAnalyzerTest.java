
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class LogAnalyzerTest {

    @TempDir
    Path tempDir;

    private Path createLogFile(String content) throws IOException {
        Path file = tempDir.resolve("logs.txt");
        Files.writeString(file, content);
        return file;
    }

    // Тест 1. Чтение корректных записей из файла.
    @Test
    void readLogsReadsValidRecords() throws IOException {
        Path file = createLogFile(
                "192.168.1.1;2026-01-01T12:00:00;GET;/index.html;200;100\n" +
                        "192.168.1.2;2026-01-01T12:01:00;POST;/login;201;150"
        );

        LogAnalyzer analyzer = new LogAnalyzer();
        List<LogEntry> entries = analyzer.readLogs(file.toString());

        assertEquals(2, entries.size());
        assertEquals("192.168.1.1", entries.get(0).getIp());
        assertEquals("/login", entries.get(1).getPath());
    }

    // Тест 2. Пропуск некорректных записей.
    @Test
    void readLogsSkipsInvalidRecords() throws IOException {
        Path file = createLogFile(
                "192.168.1.1;2026-01-01T12:00:00;GET;/index.html;200;100\n" +
                        "invalid line\n" +
                        "192.168.1.2;wrong-date;GET;/about;200;100"
        );

        LogAnalyzer analyzer = new LogAnalyzer();
        List<LogEntry> entries = analyzer.readLogs(file.toString());

        assertEquals(1, entries.size());
    }

    // Тест 3. Пропуск пустых строк.
    @Test
    void readLogsSkipsEmptyLines() throws IOException {
        Path file = createLogFile(
                "192.168.1.1;2026-01-01T12:00:00;GET;/index.html;200;100\n" +
                        "\n" +
                        "192.168.1.2;2026-01-01T12:01:00;GET;/about;200;150"
        );

        LogAnalyzer analyzer = new LogAnalyzer();
        List<LogEntry> entries = analyzer.readLogs(file.toString());

        assertEquals(2, entries.size());
    }

    // Тест 4. Обработка отсутствующего файла.
    @Test
    void readLogsThrowsExceptionForMissingFile() {
        LogAnalyzer analyzer = new LogAnalyzer();

        assertThrows(
                IOException.class,
                () -> analyzer.readLogs(
                        tempDir.resolve("missing.txt").toString()
                )
        );
    }

    // Тест 5. Многопоточный анализ нескольких записей.
    @Test
    void analyzeProcessesAllRecords() throws Exception {
        LogAnalyzer analyzer = new LogAnalyzer();

        List<LogEntry> entries = List.of(
                new LogEntry(
                        "192.168.1.1",
                        java.time.LocalDateTime.parse("2026-01-01T12:00:00"),
                        "GET", "/index.html", 200, 100
                ),
                new LogEntry(
                        "192.168.1.2",
                        java.time.LocalDateTime.parse("2026-01-01T12:01:00"),
                        "POST", "/login", 201, 200
                )
        );

        LogStatistics statistics = analyzer.analyze(entries, 2);

        assertNotNull(statistics);
    }

    // Тест 6. Анализ пустого списка записей.
    @Test
    void analyzeProcessesEmptyList() throws Exception {
        LogAnalyzer analyzer = new LogAnalyzer();

        LogStatistics statistics = analyzer.analyze(List.of(), 2);

        assertNotNull(statistics);
    }
}
