package lab3;

public final class ConsoleSink implements Sink {
    @Override
    public void write(String line) {
        System.err.println(line);
    }
}
