package lab3;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public final class LinesCarReader implements CarReader {
    private final Logger logger;

    public LinesCarReader(Logger logger) {
        this.logger = logger;
    }

    @Override
    public Result readAll(Path source) throws IOException {
        List<Car> cars = new ArrayList<>();
        int rejected = 0;
        try (BufferedReader reader = Files.newBufferedReader(source)) {
            int number = 0;
            for (String raw; (raw = reader.readLine()) != null; ) {
                number++;
                String line = raw.strip();
                if (line.isEmpty()) {
                    continue;
                }
                String[] fields = line.split("\\s+");
                try {
                    if (fields.length != 5) {
                        throw new InvalidCarException("expected 5 fields, got " + fields.length);
                    }
                    Car car = CarParser.parse(fields[0], fields[1], fields[2], fields[3], fields[4]);
                    cars.add(car);
                    logger.trace("Read car " + car.id() + " from line " + number);
                } catch (InvalidCarException e) {
                    rejected++;
                    logger.error("Rejected car " + fields[0] + " on line " + number + ": " + e.getMessage());
                }
            }
        }
        return new Result(cars, rejected);
    }
}
