package id.resipark.util;

/**
 * Utility encoding CSV (RFC 4180) dengan UTF-8 BOM agar dapat dibuka rapi di Microsoft Excel.
 */
public final class CsvUtil {
    private CsvUtil() {
    }

    public static String escape(String value) {
        if (value == null) {
            return "";
        }
        String s = value.replace("\r\n", " ").replace('\n', ' ').replace('\r', ' ');
        if (s.contains(",") || s.contains("\"") || s.contains(";")) {
            return "\"" + s.replace("\"", "\"\"") + "\"";
        }
        return s;
    }

    public static String row(Object... cols) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < cols.length; i++) {
            if (i > 0) {
                sb.append(",");
            }
            sb.append(escape(cols[i] == null ? "" : String.valueOf(cols[i])));
        }
        sb.append("\r\n");
        return sb.toString();
    }
}
