package lab3;

public final class InvalidCarException extends Exception {
    private static final long serialVersionUID = 1L;

    public InvalidCarException(String message) {
        super(message);
    }
}
