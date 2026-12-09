package lab3;

import com.google.gson.JsonObject;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

public final class JsonFormatter implements Formatter {
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss");

    @Override
    public String format(LogLevel level, String name, String message) {
        JsonObject event = new JsonObject();
        event.addProperty("time", LocalTime.now().format(TIME));
        event.addProperty("level", level.name());
        event.addProperty("logger", name);
        event.addProperty("message", message);
        return event.toString();
    }
}
