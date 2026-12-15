package id.resipark.util;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * Utility sederhana untuk encoding JSON dan parsing request body/query parameter
 * tanpa ketergantungan library eksternal.
 */
public final class JsonUtil {
    private JsonUtil() {
    }

    public static String quote(String text) {
        if (text == null) {
            return "null";
        }
        StringBuilder sb = new StringBuilder("\"");
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            switch (ch) {
                case '"':
                    sb.append("\\\"");
                    break;
                case '\\':
                    sb.append("\\\\");
                    break;
                case '\b':
                    sb.append("\\b");
                    break;
                case '\f':
                    sb.append("\\f");
                    break;
                case '\n':
                    sb.append("\\n");
                    break;
                case '\r':
                    sb.append("\\r");
                    break;
                case '\t':
                    sb.append("\\t");
                    break;
                default:
                    if (ch < 0x20) {
                        sb.append(String.format("\\u%04x", (int) ch));
                    } else {
                        sb.append(ch);
                    }
                    break;
            }
        }
        sb.append("\"");
        return sb.toString();
    }

    public static Map<String, String> parseQueryParams(String rawQuery) {
        Map<String, String> params = new HashMap<>();
        if (rawQuery == null || rawQuery.isBlank()) {
            return params;
        }
        String[] pairs = rawQuery.split("&");
        for (String pair : pairs) {
            int idx = pair.indexOf('=');
            if (idx >= 0) {
                String key = URLDecoder.decode(pair.substring(0, idx), StandardCharsets.UTF_8);
                String val = URLDecoder.decode(pair.substring(idx + 1), StandardCharsets.UTF_8);
                params.put(key, val);
            } else {
                String key = URLDecoder.decode(pair, StandardCharsets.UTF_8);
                params.put(key, "");
            }
        }
        return params;
    }

    /**
     * Parser ringan untuk JSON flat object ({"key":"value","num":12,"flag":true})
     * maupun x-www-form-urlencoded.
     */
    public static Map<String, String> parseBody(String body) {
        Map<String, String> result = new HashMap<>();
        if (body == null || body.isBlank()) {
            return result;
        }
        String trimmed = body.trim();
        if (!trimmed.startsWith("{")) {
            return parseQueryParams(trimmed);
        }

        int i = 1;
        int len = trimmed.length();
        while (i < len) {
            while (i < len && (Character.isWhitespace(trimmed.charAt(i)) || trimmed.charAt(i) == ',')) {
                i++;
            }
            if (i >= len || trimmed.charAt(i) == '}') {
                break;
            }
            if (trimmed.charAt(i) != '"') {
                i++;
                continue;
            }
            int[] nextIdx = new int[1];
            String key = readJsonString(trimmed, i, nextIdx);
            i = nextIdx[0];

            while (i < len && trimmed.charAt(i) != ':') {
                i++;
            }
            i++; // lewati ':'
            while (i < len && Character.isWhitespace(trimmed.charAt(i))) {
                i++;
            }
            if (i >= len) {
                break;
            }

            String val;
            if (trimmed.charAt(i) == '"') {
                val = readJsonString(trimmed, i, nextIdx);
                i = nextIdx[0];
            } else {
                int start = i;
                while (i < len && trimmed.charAt(i) != ',' && trimmed.charAt(i) != '}') {
                    i++;
                }
                val = trimmed.substring(start, i).trim();
                if ("null".equals(val)) {
                    val = "";
                }
            }
            result.put(key, val);
        }
        return result;
    }

    private static String readJsonString(String src, int startQuote, int[] outNextIndex) {
        StringBuilder sb = new StringBuilder();
        int i = startQuote + 1;
        while (i < src.length()) {
            char ch = src.charAt(i);
            if (ch == '\\' && i + 1 < src.length()) {
                char next = src.charAt(i + 1);
                switch (next) {
                    case '"': sb.append('"'); break;
                    case '\\': sb.append('\\'); break;
                    case '/': sb.append('/'); break;
                    case 'b': sb.append('\b'); break;
                    case 'f': sb.append('\f'); break;
                    case 'n': sb.append('\n'); break;
                    case 'r': sb.append('\r'); break;
                    case 't': sb.append('\t'); break;
                    case 'u':
                        if (i + 5 < src.length()) {
                            String hex = src.substring(i + 2, i + 6);
                            sb.append((char) Integer.parseInt(hex, 16));
                            i += 4;
                        }
                        break;
                    default:
                        sb.append(next);
                        break;
                }
                i += 2;
            } else if (ch == '"') {
                i++;
                break;
            } else {
                sb.append(ch);
                i++;
            }
        }
        outNextIndex[0] = i;
        return sb.toString();
    }
}
