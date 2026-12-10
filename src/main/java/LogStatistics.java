
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.logging.Logger;

public class LogStatistics {

    private static final Logger LOGGER =
            Logger.getLogger(LogStatistics.class.getName());

    private final Map<Integer, Integer> statusCounts = new HashMap<>();
    private final Map<String, Integer> requestsByIp = new HashMap<>();
    private final Map<String, PathStatistics> pathStatistics = new HashMap<>();

    public void add(LogEntry entry) {
        Objects.requireNonNull(entry, "Запись не должна быть null");

        requestsByIp.merge(entry.getIp(), 1, Integer::sum);
        statusCounts.merge(entry.getStatus(), 1, Integer::sum);

        pathStatistics.computeIfAbsent(
                entry.getPath(), key -> new PathStatistics()
        ).add(entry.getTimeMs());
    }

    public void merge(LogStatistics other) {
        Objects.requireNonNull(other, "Статистика не должна быть null");

        if (this == other) {
            throw new IllegalArgumentException(
                    "Нельзя объединить статистику саму с собой");
        }

        mergeIpStatistics(other);
        mergeStatusStatistics(other);
        mergePathStatistics(other);
    }

    private void mergeIpStatistics(LogStatistics other) {
        other.requestsByIp.forEach(
                (ip, count) -> requestsByIp.merge(ip, count, Integer::sum)
        );
    }

    private void mergeStatusStatistics(LogStatistics other) {
        other.statusCounts.forEach(
                (status, count) -> statusCounts.merge(
                        status, count, Integer::sum)
        );
    }

    private void mergePathStatistics(LogStatistics other) {
        other.pathStatistics.forEach((path, statistics) ->
                pathStatistics.computeIfAbsent(
                        path, key -> new PathStatistics()
                ).merge(statistics)
        );
    }

    public void printStatistics() {
        System.out.println("\n========== АНАЛИЗ ЛОГОВ ==========");

        printTopIps();
        printStatusCounts();
        printPathStatistics();

        System.out.println("\n==================================");
        LOGGER.info("Вывод статистики завершён");
    }

    private void printTopIps() {
        System.out.println("\nТОП-5 IP-АДРЕСОВ:");

        List<Map.Entry<String, Integer>> sortedIps =
                new ArrayList<>(requestsByIp.entrySet());

        sortedIps.sort(
                Comparator.comparing(
                        Map.Entry<String, Integer>::getValue,
                        Comparator.reverseOrder()
                ).thenComparing(Map.Entry::getKey)
        );

        sortedIps.stream()
                .limit(5)
                .forEach(entry -> System.out.println(
                        entry.getKey() + " - "
                                + entry.getValue() + " запросов"));
    }

    private void printStatusCounts() {
        System.out.println("\nРАСПРЕДЕЛЕНИЕ ПО СТАТУС-КОДАМ:");

        statusCounts.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .forEach(entry -> System.out.println(
                        entry.getKey() + " - "
                                + entry.getValue() + " запросов"));
    }

    private void printPathStatistics() {
        System.out.println("\nСТАТИСТИКА ПО ПУТЯМ:");

        pathStatistics.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .forEach(entry -> printPath(entry.getKey(), entry.getValue()));
    }

    private void printPath(String path, PathStatistics statistics) {
        System.out.println(
                path + " | Среднее время: "
                        + String.format(
                        Locale.ROOT, "%.2f", statistics.getAverage())
                        + " мс | Максимальное время: "
                        + statistics.getMax() + " мс"
        );
    }

    private static class PathStatistics {

        private long sum;
        private long max;
        private long count;

        private void add(long time) {
            sum += time;
            count++;
            max = Math.max(max, time);
        }

        private void merge(PathStatistics other) {
            sum += other.sum;
            count += other.count;
            max = Math.max(max, other.max);
        }

        private double getAverage() {
            return count == 0 ? 0 : (double) sum / count;
        }

        private long getMax() {
            return max;
        }
    }
}
