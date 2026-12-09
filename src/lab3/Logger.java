package lab3;

import java.util.Objects;

public final class Logger {
    private final String name;
    private final LogLevel level;
    private final Formatter formatter;
    private final Sink sink;

    public Logger(String name, LogLevel level, Formatter formatter, Sink sink) {
        this.name = Objects.requireNonNull(name);
        this.level = Objects.requireNonNull(level);
        this.formatter = Objects.requireNonNull(formatter);
        this.sink = Objects.requireNonNull(sink);
    }

    public void log(LogLevel messageLevel, String message) {
        if (messageLevel.compareTo(level) >= 0) {
            sink.write(formatter.format(messageLevel, name, String.valueOf(message)));
        }
    }

    public void trace(String message) {
        log(LogLevel.TRACE, message);
    }

    public void info(String message) {
        log(LogLevel.INFO, message);
    }

    public void warn(String message) {
        log(LogLevel.WARN, message);
    }

    public void error(String message) {
        log(LogLevel.ERROR, message);
    }
}
