package lab3;

public final class GasStation implements Refuelable {
    private final Stats stats;
    private final Logger logger;

    public GasStation(Stats stats, Logger logger) {
        this.stats = stats;
        this.logger = logger;
    }

    @Override
    public boolean accepts(CarType type) {
        return type == CarType.GAS;
    }

    @Override
    public void refuel(Car car) {
        logger.info("Refueling gas car " + car.id() + " (" + car.consumption() + " units)");
        stats.recordRefuel(car);
    }
}
