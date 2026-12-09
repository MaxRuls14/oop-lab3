package lab3;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class LoggerFactory implements AutoCloseable {
    private final LogLevel level;
    private final Formatter formatter;
    private final Sink sink;

    public LoggerFactory(Config config) throws ConfigException, IOException {
        this(config, null);
    }

    LoggerFactory(Config config, Path input) throws ConfigException, IOException {
        List<String> warnings = new ArrayList<>();
        String levelName = setting(config, "log.level", "INFO", warnings);
        try {
            level = LogLevel.valueOf(levelName.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new ConfigException("Unknown log.level " + levelName);
        }

        String format = setting(config, "log.format", "pattern", warnings);
        formatter = switch (format.toLowerCase(Locale.ROOT)) {
            case "pattern" -> new PatternFormatter(
                    setting(config, "log.pattern", "[%t] [%l] %n: %m", warnings));
            case "json", "structured" -> new JsonFormatter();
            default -> throw new ConfigException("Unknown log.format " + format);
        };

        String async = config.getOr("log.async", "false");
        if (!async.equals("true") && !async.equals("false")) {
            throw new ConfigException("log.async must be true or false");
        }
        String destinations = setting(config, "log.sinks", "console", warnings);
        List<Sink> sinks = new ArrayList<>();
        for (String destination : destinations.split(",", -1)) {
            switch (destination.strip().toLowerCase(Locale.ROOT)) {
                case "console" -> sinks.add(new ConsoleSink());
                case "file" -> {
                    String name = setting(config, "log.file", "app.log", warnings);
                    Path path = config.resolvePath("log.file", name);
                    if (config.pointsToConfig(path) || (input != null && sameFile(path, input))) {
                        throw new ConfigException("log.file must be separate from the config and car input");
                    }
                    sinks.add(new FileSink(path));
                }
                default -> throw new ConfigException("Unknown log.sinks entry '" + destination.strip() + "'");
            }
        }

        Sink output = sinks.size() == 1 ? sinks.get(0) : new MultiSink(sinks);
        sink = Boolean.parseBoolean(async) ? new AsyncSink(output) : output;
        Logger logger = create("Config");
        warnings.forEach(logger::warn);
    }

    public Logger create(String name) {
        return new Logger(name, level, formatter, sink);
    }

    @Override
    public void close() {
        if (sink instanceof AsyncSink async) {
            async.close();
        }
    }

    private static String setting(Config config, String key, String fallback, List<String> warnings) {
        String value = config.get(key);
        if (value == null) {
            warnings.add(key + " is missing, using default " + fallback);
            return fallback;
        }
        return value;
    }

    private static boolean sameFile(Path a, Path b) throws IOException {
        return a.equals(b) || (Files.exists(a) && Files.exists(b) && Files.isSameFile(a, b));
    }
}
