package lab3;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.TypeAdapter;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public final class JsonCarReader implements CarReader {
    private static final TypeAdapter<JsonElement> JSON = new Gson().getAdapter(JsonElement.class);
    private final Logger logger;

    public JsonCarReader(Logger logger) {
        this.logger = logger;
    }

    @Override
    public Result readAll(Path source) throws IOException {
        List<Car> cars = new ArrayList<>();
        int rejected = 0;
        try (JsonReader reader = new JsonReader(Files.newBufferedReader(source))) {
            reader.beginArray();
            int number = 0;
            while (reader.hasNext()) {
                number++;
                JsonElement entry = JSON.read(reader);
                try {
                    Car car = parse(entry);
                    cars.add(car);
                    logger.trace("Read car " + car.id() + " from JSON record " + number);
                } catch (InvalidCarException e) {
                    rejected++;
                    JsonElement id = entry.isJsonObject() ? entry.getAsJsonObject().get("id") : null;
                    String car = id != null && id.isJsonPrimitive() ? " car " + id.getAsString() : " car";
                    logger.error("Rejected" + car + " at JSON record " + number + ": " + e.getMessage());
                }
            }
            reader.endArray();
            if (reader.peek() != JsonToken.END_DOCUMENT) {
                throw new IOException("Unexpected content after the JSON array in " + source);
            }
        } catch (JsonParseException | IllegalStateException e) {
            throw new IOException("Invalid car JSON in " + source + ": " + e.getMessage(), e);
        }
        return new Result(cars, rejected);
    }

    private static Car parse(JsonElement entry) throws InvalidCarException {
        if (!entry.isJsonObject()) {
            throw new InvalidCarException("expected a car object");
        }
        JsonObject car = entry.getAsJsonObject();
        return CarParser.parse(field(car, "id", JsonToken.NUMBER),
                field(car, "type", JsonToken.STRING), field(car, "passengers", JsonToken.STRING),
                field(car, "isDining", JsonToken.BOOLEAN), field(car, "consumption", JsonToken.NUMBER));
    }

    private static String field(JsonObject car, String key, JsonToken type) throws InvalidCarException {
        JsonElement value = car.get(key);
        if (value == null || value.isJsonNull()) {
            throw new InvalidCarException(key + " is missing or null");
        }
        if (!value.isJsonPrimitive() || switch (type) {
            case NUMBER -> !value.getAsJsonPrimitive().isNumber();
            case STRING -> !value.getAsJsonPrimitive().isString();
            case BOOLEAN -> !value.getAsJsonPrimitive().isBoolean();
            default -> true;
        }) {
            throw new InvalidCarException(key + " must be a JSON " + type + ", got " + value);
        }
        return value.getAsString();
    }
}
