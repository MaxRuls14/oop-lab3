package lab3;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.InvalidPathException;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

public final class Main {
    public static void main(String[] args) {
        if (args.length > 1) {
            System.err.println("Usage: java -cp 'out:lib/*' lab3.Main [stations.conf]");
            System.exit(2);
        }
        try {
            Path configFile = Path.of(args.length == 0 ? "stations-good.conf" : args[0]);
            JsonObject result = run(configFile);
            System.out.println(new GsonBuilder().setPrettyPrinting().create().toJson(result));
        } catch (NoSuchFileException e) {
            System.err.println("ERROR File not found: " + e.getFile());
            System.exit(1);
        } catch (ConfigException | IOException | UncheckedIOException | InvalidPathException e) {
            System.err.println("ERROR " + e.getMessage());
            System.exit(1);
        }
    }

    private static JsonObject run(Path configFile) throws ConfigException, IOException {
        Config config = Config.load(configFile);
        Path input = config.resolvePath("input", config.getOr("input", "cars.txt"));
        int serveEvery = serveEvery(config.getOr("serve.every", "5"));
        Long seed = seed(config.get("seed"));
        try (LoggerFactory loggers = new LoggerFactory(config, input)) {
            Logger logger = loggers.create("Dispatcher");
            Stats stats = new Stats();
            List<CarStation> stations = new StationFactory(stats, loggers).createAll(config);
            CarReader reader = reader(input, loggers.create("CarReader"));
            CarReader.Result inputCars = reader.readAll(input);
            stats.recordRejections(inputCars.rejected());

            Dispatcher dispatcher = new Dispatcher(stations, serveEvery, logger);
            for (Car car : inputCars.cars()) {
                try {
                    dispatcher.dispatch(car);
                } catch (NoStationException e) {
                    logger.error(e.getMessage());
                    stats.recordUnserved();
                }
            }
            dispatcher.finish();

            JsonObject result = stats.toJson(seed);
            logger.info("Final stats " + result);
            return result;
        }
    }

    private static CarReader reader(Path input, Logger logger) throws ConfigException {
        String name = input.toString().toLowerCase(Locale.ROOT);
        if (name.endsWith(".txt")) {
            return new LinesCarReader(logger);
        }
        if (name.endsWith(".json")) {
            return new JsonCarReader(logger);
        }
        throw new ConfigException("input must be a .txt or .json file: " + input);
    }

    private static int serveEvery(String value) throws ConfigException {
        try {
            int count = Integer.parseInt(value);
            if (count > 0) {
                return count;
            }
        } catch (NumberFormatException ignored) {
            // Report the same configuration error for either invalid value.
        }
        throw new ConfigException("serve.every must be a positive integer, got " + value);
    }

    private static Long seed(String value) throws ConfigException {
        if (value == null) {
            return null;
        }
        try {
            return Long.valueOf(value);
        } catch (NumberFormatException e) {
            throw new ConfigException("seed must be an integer, got " + value);
        }
    }
}
