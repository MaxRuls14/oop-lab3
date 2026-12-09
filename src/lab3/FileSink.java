package lab3;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

public final class FileSink implements Sink {
    private final Path path;

    public FileSink(Path path) {
        this.path = path;
    }

    @Override
    public void write(String line) {
        try {
            Files.writeString(path, line + System.lineSeparator(),
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot append to log file " + path, e);
        }
    }
}
