package lab3;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

public final class PatternFormatter implements Formatter {
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss");
    private final String pattern;

    public PatternFormatter(String pattern) {
        this.pattern = pattern;
    }

    @Override
    public String format(LogLevel level, String name, String message) {
        String time = LocalTime.now().format(TIME);
        StringBuilder result = new StringBuilder();
        // Scan the template once so tokens in inserted text stay literal.
        for (int i = 0; i < pattern.length(); i++) {
            char c = pattern.charAt(i);
            if (c == '%' && i + 1 < pattern.length()) {
                String replacement = switch (pattern.charAt(i + 1)) {
                    case 't' -> time;
                    case 'l' -> level.name();
                    case 'n' -> name;
                    case 'm' -> message;
                    default -> null;
                };
                if (replacement != null) {
                    result.append(replacement);
                    i++;
                    continue;
                }
            }
            result.append(c);
        }
        return result.toString();
    }
}
