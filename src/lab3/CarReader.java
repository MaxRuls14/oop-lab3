package lab3;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

public interface CarReader {
    Result readAll(Path source) throws IOException;

    record Result(List<Car> cars, int rejected) {
        public Result {
            cars = List.copyOf(cars);
        }
    }
}
