
import java.util.List;
import java.util.concurrent.Callable;
import java.util.logging.Level;
import java.util.logging.Logger;

public class LogAnalysisTask implements Callable<LogStatistics> {

    private static final Logger LOGGER =
            Logger.getLogger(LogAnalysisTask.class.getName());

    private final List<LogEntry> entries;

    public LogAnalysisTask(List<LogEntry> entries) {
        if (entries == null) {
            throw new IllegalArgumentException(
                    "Список записей не должен быть null");
        }

        this.entries = List.copyOf(entries);
    }

    @Override
    public LogStatistics call() {
        LOGGER.info("Поток начал обработку " + entries.size() + " записей");

        try {
            LogStatistics statistics = calculateStatistics();

            LOGGER.info("Обработка части данных завершена");
            return statistics;

        } catch (RuntimeException e) {
            LOGGER.log(Level.SEVERE, "Ошибка обработки записей", e);
            throw e;
        }
    }

    private LogStatistics calculateStatistics() {
        LogStatistics statistics = new LogStatistics();

        for (LogEntry entry : entries) {
            statistics.add(entry);
        }

        return statistics;
    }
}
