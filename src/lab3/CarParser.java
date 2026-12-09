package lab3;

final class CarParser {
    static Car parse(String id, String type, String passengers, String dining, String consumption)
            throws InvalidCarException {
        int carId = integer(id, "id");
        CarType fuel;
        try {
            fuel = CarType.valueOf(type);
        } catch (IllegalArgumentException e) {
            throw new InvalidCarException("unknown type " + type);
        }

        if (passengers.equals("null")) {
            throw new InvalidCarException("passengers is missing or null");
        }
        Passengers riders;
        try {
            riders = Passengers.valueOf(passengers);
        } catch (IllegalArgumentException e) {
            throw new InvalidCarException("unknown passengers " + passengers);
        }

        if (!dining.equals("true") && !dining.equals("false")) {
            throw new InvalidCarException("isDining must be true or false, got " + dining);
        }
        int amount = integer(consumption, "consumption");
        if (amount < 0) {
            throw new InvalidCarException("negative consumption " + amount);
        }
        return new Car(carId, fuel, riders, Boolean.parseBoolean(dining), amount);
    }

    private static int integer(String value, String field) throws InvalidCarException {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            throw new InvalidCarException(field + " must be an integer, got " + value);
        }
    }
}
