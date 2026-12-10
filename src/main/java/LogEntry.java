
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.Objects;

public class LogEntry implements Comparable<LogEntry> {

    private final String ip;
    private final LocalDateTime timestamp;
    private final String method;
    private final String path;
    private final int status;
    private final long timeMs;

    private static final Comparator<LogEntry> COMPARATOR =
            Comparator.comparing(LogEntry::getTimestamp)
                    .thenComparing(LogEntry::getIp)
                    .thenComparing(LogEntry::getMethod)
                    .thenComparing(LogEntry::getPath)
                    .thenComparingInt(LogEntry::getStatus)
                    .thenComparingLong(LogEntry::getTimeMs);

    public LogEntry(String ip, LocalDateTime timestamp,
                    String method, String path,
                    int status, long timeMs) {

        if (ip == null || ip.isBlank()
                || timestamp == null
                || method == null || method.isBlank()
                || path == null || path.isBlank()
                || status < 100 || status > 599
                || timeMs < 0) {
            throw new IllegalArgumentException(
                    "Некорректные данные записи журнала");
        }

        this.ip = ip.trim();
        this.timestamp = timestamp;
        this.method = method.trim();
        this.path = path.trim();
        this.status = status;
        this.timeMs = timeMs;
    }

    public String getIp() {
        return ip;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public String getMethod() {
        return method;
    }

    public String getPath() {
        return path;
    }

    public int getStatus() {
        return status;
    }

    public long getTimeMs() {
        return timeMs;
    }

    @Override
    public int compareTo(LogEntry other) {
        Objects.requireNonNull(other, "Объект не должен быть null");
        return COMPARATOR.compare(this, other);
    }

    @Override
    public boolean equals(Object object) {
        if (this == object) {
            return true;
        }

        if (!(object instanceof LogEntry other)) {
            return false;
        }

        return status == other.status
                && timeMs == other.timeMs
                && Objects.equals(ip, other.ip)
                && Objects.equals(timestamp, other.timestamp)
                && Objects.equals(method, other.method)
                && Objects.equals(path, other.path);
    }

    @Override
    public int hashCode() {
        return Objects.hash(
                ip, timestamp, method, path, status, timeMs);
    }

    @Override
    public String toString() {
        return ip + ";" + timestamp + ";" + method + ";"
                + path + ";" + status + ";" + timeMs;
    }
}
