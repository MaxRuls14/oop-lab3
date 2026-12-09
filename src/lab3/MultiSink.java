package lab3;

import java.util.List;

public final class MultiSink implements Sink {
    private final List<Sink> sinks;

    public MultiSink(List<Sink> sinks) {
        this.sinks = List.copyOf(sinks);
    }

    @Override
    public void write(String line) {
        for (Sink sink : sinks) {
            sink.write(line);
        }
    }
}
