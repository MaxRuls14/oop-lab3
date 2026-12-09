package lab3;

import java.util.List;

public final class Dispatcher {
    private final List<CarStation> stations;
    private final int serveEvery;
    private final Logger logger;
    private int attempted;

    public Dispatcher(List<CarStation> stations, int serveEvery, Logger logger) {
        if (serveEvery < 1) {
            throw new IllegalArgumentException("serveEvery must be positive");
        }
        this.stations = List.copyOf(stations);
        this.serveEvery = serveEvery;
        this.logger = logger;
    }

    public void dispatch(Car car) throws NoStationException {
        try {
            for (CarStation station : stations) {
                if (station.canServe(car)) {
                    if (!station.isFull()) {
                        station.addCar(car);
                        return;
                    }
                    logger.warn("Station " + station.name() + " is full for car "
                            + car.id() + ", trying the next station");
                }
            }
            throw new NoStationException(car);
        } finally {
            if (++attempted == serveEvery) {
                finish();
            }
        }
    }

    public void finish() {
        for (CarStation station : stations) {
            station.serveCars();
        }
        attempted = 0;
    }
}
