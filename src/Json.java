import java.util.Map;
import java.util.StringJoiner;

/**
 * A tiny JSON writer for flat objects like {"key": "value"}.
 * Enough for this project, so no external library is needed.
 */
public final class Json {
    private Json() {}

    public static String object(Map<String, ?> fields) {
        StringJoiner joiner = new StringJoiner(", ", "{", "}");
        for (Map.Entry<String, ?> field : fields.entrySet()) {
            joiner.add(quote(field.getKey()) + ": " + value(field.getValue()));
        }
        return joiner.toString();
    }

    private static String value(Object value) {
        if (value == null) {
            return "null";
        }
        if (value instanceof Number || value instanceof Boolean) {
            return value.toString();
        }
        return quote(value.toString());
    }

    private static String quote(String text) {
        StringBuilder sb = new StringBuilder("\"");
        for (char c : text.toCharArray()) {
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> {
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
                }
            }
        }
        return sb.append('"').toString();
    }
}
