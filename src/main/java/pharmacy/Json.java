// Puts this class in the `pharmacy` package.
package pharmacy;

// Imports BigDecimal (the type MySQL uses for money columns).
import java.math.BigDecimal;
// Imports List so we can recognise lists of rows.
import java.util.List;
// Imports Map so we can recognise rows (column name to value).
import java.util.Map;

/** Tiny JSON writer: handles Map, List, numbers, booleans, null and text. */
// Declares the class `Json`.
public class Json {

    // Main method: converts any Java object into a JSON text. It calls itself for nested data.
    public static String of(Object o) {
        // A Java null becomes JSON `null`.
        if (o == null) return "null";
        // Money values are written as plain numbers (for example 154.00, never 1.54E2).
        if (o instanceof BigDecimal) return ((BigDecimal) o).toPlainString();
        // Normal numbers and true/false are written as they are.
        if (o instanceof Number || o instanceof Boolean) return o.toString();

        // Creates a text builder used for maps and lists.
        StringBuilder sb = new StringBuilder();
        // If the object is a Map (a database row or a result object)...
        if (o instanceof Map) {
            // ...start a JSON object with `{`.
            sb.append('{');
            // Remembers whether we are on the first entry (to decide about commas).
            boolean first = true;
            // Loops over every key/value pair in the map.
            for (Map.Entry<?, ?> e : ((Map<?, ?>) o).entrySet()) {
                // Adds a comma before every entry except the first.
                if (!first) sb.append(',');
                // After the first entry, commas are needed from now on.
                first = false;
                // Writes `"key":value`; the value is converted by calling `of()` again
                // (recursion).
                sb.append(text(String.valueOf(e.getKey()))).append(':').append(of(e.getValue()));
            }
            // Closes the object with `}` and returns the finished JSON text.
            return sb.append('}').toString();
        }
        // If the object is a List (for example a list of rows)...
        if (o instanceof List) {
            // ...start a JSON array with `[`.
            sb.append('[');
            // Remembers whether we are on the first item.
            boolean first = true;
            // Loops over each item in the list.
            for (Object item : (List<?>) o) {
                // Adds a comma before every item except the first.
                if (!first) sb.append(',');
                // After the first item, commas are needed.
                first = false;
                // Converts the item to JSON (again by recursion) and adds it.
                sb.append(of(item));
            }
            // Closes the array with `]` and returns it.
            return sb.append(']').toString();
        }
        // Anything else (text, dates) is written as a quoted JSON string.
        return text(o.toString());      // dates and everything else become text
    }

    // Helper that turns a Java string into a safe quoted JSON string.
    private static String text(String s) {
        // Starts the result with an opening double quote.
        StringBuilder sb = new StringBuilder("\"");
        // Goes through the text one character at a time.
        for (char c : s.toCharArray()) {
            // Checks which special character it is.
            switch (c) {
                // A double quote is written as `\"` so it does not end the string.
                case '"':  sb.append("\\\""); break;
                // A backslash is written as `\\`.
                case '\\': sb.append("\\\\"); break;
                // A new line is written as `\n`.
                case '\n': sb.append("\\n"); break;
                // A carriage return is written as `\r`.
                case '\r': sb.append("\\r"); break;
                // A tab is written as `\t`.
                case '\t': sb.append("\\t"); break;
                // Any other character...
                default:
                    // ...if it is an invisible control character, it is written as a unicode
                    // escape code (backslash, u and four hex digits).
                    if (c < 0x20) sb.append(String.format("\\u%04x", (int) c));
                    // ...otherwise it is copied unchanged.
                    else sb.append(c);
            }
        }
        // Adds the closing quote and returns the finished string.
        return sb.append('"').toString();
    }
}
