package lab3;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class Config {
    record StationSetting(String name, String value, int line) {}

    private final Path source;
    private final Map<String, String> settings;
    private final List<StationSetting> stations;

    private Config(Path source, Map<String, String> settings, List<StationSetting> stations) {
        this.source = source;
        this.settings = settings;
        this.stations = List.copyOf(stations);
    }

    public static Config load(Path source) throws IOException, ConfigException {
        Map<String, String> settings = new LinkedHashMap<>();
        List<StationSetting> stations = new ArrayList<>();
        try (BufferedReader reader = Files.newBufferedReader(source)) {
            int number = 0;
            for (String raw; (raw = reader.readLine()) != null; ) {
                number++;
                String line = raw.strip();
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }

                int equals = line.indexOf('=');
                String key = (equals < 0 ? line : line.substring(0, equals)).strip();
                String value = equals < 0 ? "" : line.substring(equals + 1).strip();
                if (key.startsWith("station.")) {
                    stations.add(new StationSetting(key.substring("station.".length()), value, number));
                } else if (equals < 1 || key.isEmpty()) {
                    throw new ConfigException(source.getFileName() + " line " + number
                            + " must have the form key = value");
                }
                settings.put(key, value);
            }
        }
        return new Config(source.toAbsolutePath().normalize(), settings, stations);
    }

    public String get(String key) {
        return settings.get(key);
    }

    public String getOr(String key, String defaultValue) {
        return settings.getOrDefault(key, defaultValue);
    }

    List<StationSetting> stations() {
        return stations;
    }

    Path resolvePath(String key, String value) throws ConfigException {
        if (value.isBlank()) {
            throw new ConfigException(key + " requires a file name");
        }
        try {
            return source.resolveSibling(value).normalize();
        } catch (InvalidPathException e) {
            throw new ConfigException(key + " has an invalid path: " + e.getReason());
        }
    }

    boolean pointsToConfig(Path path) throws IOException {
        return path.equals(source) || (Files.exists(path) && Files.isSameFile(path, source));
    }
}
