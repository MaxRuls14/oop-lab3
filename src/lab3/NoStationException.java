package lab3;

public final class NoStationException extends Exception {
    private static final long serialVersionUID = 1L;

    public NoStationException(Car car) {
        super("No station available for car " + car.id() + " (" + car.type()
                + ", " + car.passengers() + ", dining=" + car.isDining() + ")");
    }
}
