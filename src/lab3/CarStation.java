package lab3;

import java.util.Objects;

public final class CarStation {
    private final String name;
    private final Queue<Car> queue;
    private final Refuelable fuel;
    private final Dineable dining;
    private final Logger logger;

    public CarStation(String name, Queue<Car> queue, Refuelable fuel, Dineable dining, Logger logger) {
        this.name = name;
        this.queue = Objects.requireNonNull(queue);
        this.fuel = Objects.requireNonNull(fuel);
        this.dining = Objects.requireNonNull(dining);
        this.logger = logger;
    }

    public boolean canServe(Car car) {
        return fuel.accepts(car.type()) && (!car.isDining() || dining.accepts(car.passengers()));
    }

    public boolean isFull() {
        return queue.isFull();
    }

    public String name() {
        return name;
    }

    public void addCar(Car car) {
        queue.enqueue(car);
        logger.trace("Added car " + car.id() + " to station " + name + "'s queue");
    }

    public void serveCars() {
        int served = 0;
        for (Car car; (car = queue.dequeue()) != null; ) {
            if (car.isDining()) {
                dining.serveDinner(car);
            }
            fuel.refuel(car);
            served++;
        }
        if (served > 0) {
            logger.info("Station " + name + " served " + served + " cars");
        }
    }
}
