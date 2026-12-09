package lab3;

import com.google.gson.JsonObject;
import java.util.EnumMap;
import java.util.Map;

public final class Stats {
    private final Map<CarType, Integer> fuelCounts = new EnumMap<>(CarType.class);
    private final Map<CarType, Long> consumption = new EnumMap<>(CarType.class);
    private final Map<Passengers, Integer> passengerCounts = new EnumMap<>(Passengers.class);
    private final Map<Passengers, Integer> dinnerCounts = new EnumMap<>(Passengers.class);
    private int served;
    private int rejected;
    private int unserved;
    private int dining;

    void recordRefuel(Car car) {
        served++;
        fuelCounts.merge(car.type(), 1, Integer::sum);
        consumption.merge(car.type(), (long) car.consumption(), Long::sum);
        passengerCounts.merge(car.passengers(), 1, Integer::sum);
    }

    void recordDinner(Passengers passengers) {
        dining++;
        dinnerCounts.merge(passengers, 1, Integer::sum);
    }

    void recordRejections(int count) {
        rejected += count;
    }

    void recordUnserved() {
        unserved++;
    }

    JsonObject toJson(Long seed) {
        JsonObject result = new JsonObject();
        if (seed != null) {
            result.addProperty("SEED", seed);
        }
        result.addProperty("TOTAL", served + rejected + unserved);
        result.addProperty("REJECTED", rejected);
        result.addProperty("SERVED", served);
        result.addProperty("UNSERVED", unserved);

        JsonObject fuelUsed = new JsonObject();
        for (CarType type : CarType.values()) {
            result.addProperty(type.name(), fuelCounts.getOrDefault(type, 0));
            fuelUsed.addProperty(type.name(), consumption.getOrDefault(type, 0L));
        }
        JsonObject diners = new JsonObject();
        for (Passengers passengers : Passengers.values()) {
            result.addProperty(passengers.name(), passengerCounts.getOrDefault(passengers, 0));
            diners.addProperty(passengers.name(), dinnerCounts.getOrDefault(passengers, 0));
        }
        result.addProperty("DINING", dining);
        result.addProperty("NOT_DINING", served - dining);
        result.add("DINING_BY", diners);
        result.add("CONSUMPTION", fuelUsed);
        return result;
    }
}
