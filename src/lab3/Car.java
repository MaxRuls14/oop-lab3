package lab3;

import java.util.Objects;

public record Car(int id, CarType type, Passengers passengers, boolean isDining, int consumption) {
    public Car {
        Objects.requireNonNull(type);
        Objects.requireNonNull(passengers);
        if (consumption < 0) {
            throw new IllegalArgumentException("Consumption must be nonnegative");
        }
    }
}
