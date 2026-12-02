import java.time.temporal.TemporalAccessor;

/** Small helpers for storing values as text in SQLite. */
final class SqlValues {
    private SqlValues() {
    }

    /** ISO-8601 text for a date/time, or null. */
    static String text(TemporalAccessor value) {
        return value == null ? null : value.toString();
    }

    static String text(Enum<?> value) {
        return value == null ? null : value.name();
    }

    /** Next numeric id after ids like "A1", "A2", ... ("A7" -> 8). */
    static int nextId(Iterable<String> ids) {
        int max = 0;
        for (String id : ids) {
            String digits = id.replaceAll("\\D", "");
            if (!digits.isEmpty()) {
                max = Math.max(max, Integer.parseInt(digits));
            }
        }
        return max + 1;
    }
}