import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

public class LogAnalyzer {

    private static final Logger LOGGER =
            Logger.getLogger(LogAnalyzer.class.getName());

    public List<LogEntry> readLogs(String fileName) throws IOException {
        List<LogEntry> entries = new ArrayList<>();

        LOGGER.info("Начало чтения файла: " + fileName);

        try (BufferedReader reader = Files.newBufferedReader(
                Path.of(fileName), StandardCharsets.UTF_8)) {

            String line;
            int lineNumber = 0;

            while ((line = reader.readLine()) != null) {
                lineNumber++;
                readLine(line, lineNumber, entries);
            }
        }

        LOGGER.info("Чтение завершено. Записей: " + entries.size());
        return entries;
    }

    private void readLine(
            String line, int lineNumber, List<LogEntry> entries) {

        if (line.isBlank()) {
            return;
        }

        try {
            entries.add(parseLine(line));
        } catch (RuntimeException e) {
            LOGGER.log(
                    Level.WARNING,
                    "Ошибка в строке " + lineNumber + ": " + e.getMessage()
            );
        }
    }

    private LogEntry parseLine(String line) {
        String[] parts = line.split(";", -1);

        if (parts.length != 6) {
            throw new IllegalArgumentException(
                    "Ожидалось 6 полей, получено: " + parts.length);
        }

        return new LogEntry(
                parts[0].trim(),
                LocalDateTime.parse(parts[1].trim()),
                parts[2].trim(),
                parts[3].trim(),
                Integer.parseInt(parts[4].trim()),
                Long.parseLong(parts[5].trim())
        );
    }

    public LogStatistics analyze(
            List<LogEntry> entries, int S)
            throws InterruptedException, ExecutionException {

        validateInput(entries, S);

        if (entries.isEmpty()) {
            LOGGER.warning("Список записей пуст");
            return new LogStatistics();
        }

        List<LogEntry> data = List.copyOf(entries);
        int threadCount = Math.min(S, data.size());

        LOGGER.info("Начало многопоточного анализа. Задач: " + threadCount);

        ExecutorService executor =
                Executors.newFixedThreadPool(threadCount);

        try {
            List<Callable<LogStatistics>> tasks =
                    createTasks(data, threadCount);

            List<LogStatistics> results =
                    executeTasks(executor, tasks);

            return mergeResults(results);

        } finally {
            shutdownExecutor(executor);
        }
    }

    private void validateInput(List<LogEntry> entries, int S) {
        if (entries == null) {
            throw new IllegalArgumentException(
                    "Список записей не должен быть null");
        }

        if (S <= 0) {
            throw new IllegalArgumentException(
                    "Количество потоков должно быть положительным");
        }
    }

    private List<Callable<LogStatistics>> createTasks(
            List<LogEntry> entries, int threadCount) {

        List<Callable<LogStatistics>> tasks = new ArrayList<>();

        for (int i = 0; i < threadCount; i++) {
            int start = i * entries.size() / threadCount;
            int end = (i + 1) * entries.size() / threadCount;

            List<LogEntry> part = entries.subList(start, end);
            tasks.add(new LogAnalysisTask(part));
        }

        return tasks;
    }

    private List<LogStatistics> executeTasks(
            ExecutorService executor,
            List<Callable<LogStatistics>> tasks)
            throws InterruptedException, ExecutionException {

        List<Future<LogStatistics>> futures = executor.invokeAll(tasks);
        List<LogStatistics> results = new ArrayList<>();

        for (Future<LogStatistics> future : futures) {
            results.add(getResult(future));
        }

        return results;
    }

    private LogStatistics getResult(Future<LogStatistics> future)
            throws InterruptedException, ExecutionException {

        try {
            return future.get();
        } catch (ExecutionException e) {
            LOGGER.log(Level.SEVERE, "Ошибка выполнения задачи", e.getCause());
            throw e;
        }
    }

    public LogStatistics mergeResults(List<LogStatistics> results) {
        if (results == null) {
            throw new IllegalArgumentException(
                    "Список результатов не должен быть null");
        }

        LogStatistics totalStatistics = new LogStatistics();

        for (LogStatistics statistics : results) {
            totalStatistics.merge(statistics);
        }

        return totalStatistics;
    }

    private void shutdownExecutor(ExecutorService executor)
            throws InterruptedException {

        executor.shutdown();

        try {
            if (!executor.awaitTermination(1, TimeUnit.MINUTES)) {
                executor.shutdownNow();

                if (!executor.awaitTermination(1, TimeUnit.MINUTES)) {
                    LOGGER.warning("Пул потоков не завершил работу");
                }
            }
        } catch (InterruptedException e) {
            executor.shutdownNow();
            Thread.currentThread().interrupt();
            throw e;
        }
    }

    public static void main(String[] args) {
        String fileName = args.length > 0 ? args[0] : "logs.txt";

        try {
            int threadCount = getThreadCount(args);
            runAnalysis(fileName, threadCount);

        } catch (IOException e) {
            LOGGER.log(Level.SEVERE, "Ошибка чтения файла", e);

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            LOGGER.log(Level.SEVERE, "Работа программы прервана", e);

        } catch (ExecutionException e) {
            LOGGER.log(Level.SEVERE, "Ошибка выполнения задачи", e.getCause());

        } catch (IllegalArgumentException e) {
            LOGGER.log(Level.SEVERE, "Некорректные параметры", e);
        }
    }

    private static int getThreadCount(String[] args) {
        if (args.length > 1) {
            return Integer.parseInt(args[1]);
        }

        return Runtime.getRuntime().availableProcessors();
    }

    private static void runAnalysis(String fileName, int threadCount)
            throws IOException, InterruptedException, ExecutionException {

        LOGGER.info("Запуск анализатора веб-сервера");

        LogAnalyzer analyzer = new LogAnalyzer();
        List<LogEntry> entries = analyzer.readLogs(fileName);

        System.out.println("Количество обработанных записей: " + entries.size());
        System.out.println("Количество потоков: " + threadCount);

        LogStatistics statistics = analyzer.analyze(entries, threadCount);
        statistics.printStatistics();

        LOGGER.info("Работа программы успешно завершена");
    }
}
