package lab3;

public final class QueueFullException extends IllegalStateException {
    private static final long serialVersionUID = 1L;

    public QueueFullException(int capacity) {
        super("Queue is full (capacity " + capacity + ")");
    }
}
