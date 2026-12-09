package lab3;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public final class StationFactory {
    private final Stats stats;
    private final LoggerFactory loggers;
    private final Logger logger;

    public StationFactory(Stats stats, LoggerFactory loggers) {
        this.stats = stats;
        this.loggers = loggers;
        this.logger = loggers.create("StationFactory");
    }

    public List<CarStation> createAll(Config config) {
        List<CarStation> stations = new ArrayList<>();
        Set<String> names = new HashSet<>();
        for (Config.StationSetting setting : config.stations()) {
            try {
                if (names.contains(setting.name())) {
                    throw new ConfigException("duplicate station name");
                }
                CarStation station = create(setting);
                names.add(station.name());
                stations.add(station);
            } catch (ConfigException e) {
                logger.error("Station '" + setting.name() + "' on config line "
                        + setting.line() + ": " + e.getMessage());
            }
        }
        return stations;
    }

    private CarStation create(Config.StationSetting setting) throws ConfigException {
        if (setting.name().isEmpty() || setting.name().chars().anyMatch(Character::isWhitespace)) {
            throw new ConfigException("expected station.NAME = fuel restaurant queue [capacity]");
        }
        String[] fields = setting.value().split("\\s+");
        if (fields.length < 3 || fields.length > 4) {
            throw new ConfigException("expected fuel restaurant queue [capacity]");
        }

        Logger stationLogger = loggers.create("Station." + setting.name());
        Refuelable fuel = switch (fields[0].toUpperCase(Locale.ROOT)) {
            case "ELECTRIC" -> new ElectricStation(stats, stationLogger);
            case "GAS" -> new GasStation(stats, stationLogger);
            default -> throw new ConfigException("unknown fuel " + fields[0]);
        };
        Dineable dining = switch (fields[1].toUpperCase(Locale.ROOT)) {
            case "PEOPLE" -> new PeopleDinner(stats, stationLogger);
            case "ROBOTS" -> new RobotDinner(stats, stationLogger);
            case "NONE" -> new NoDining();
            default -> throw new ConfigException("unknown restaurant " + fields[1]);
        };
        Queue<Car> queue = switch (fields[2].toLowerCase(Locale.ROOT)) {
            case "circular" -> {
                if (fields.length != 4) {
                    throw new ConfigException("circular queue requires a capacity");
                }
                yield allocateQueue(capacity(fields[3]), false);
            }
            case "linked" -> {
                if (fields.length == 4 && !fields[3].equals("0")) {
                    throw new ConfigException("linked queue takes no capacity (or 0)");
                }
                yield new LinkedQueue<>();
            }
            case "array" -> allocateQueue(fields.length == 4 ? capacity(fields[3]) : 8, true);
            default -> throw new ConfigException("unknown queue type " + fields[2]);
        };
        logger.info("Built station " + setting.name() + " (" + setting.value() + ")");
        return new CarStation(setting.name(), queue, fuel, dining, stationLogger);
    }

    private static Queue<Car> allocateQueue(int capacity, boolean grows) throws ConfigException {
        try {
            return grows ? new ArrayQueue<>(capacity) : new CircularQueue<>(capacity);
        } catch (OutOfMemoryError e) {
            throw new ConfigException("cannot allocate a queue with capacity " + capacity);
        }
    }

    private static int capacity(String value) throws ConfigException {
        try {
            int capacity = Integer.parseInt(value);
            if (capacity > 0) {
                return capacity;
            }
        } catch (NumberFormatException ignored) {
            // Both malformed and nonpositive capacities use the same diagnostic.
        }
        throw new ConfigException("queue capacity must be a positive integer, got " + value);
    }
}
