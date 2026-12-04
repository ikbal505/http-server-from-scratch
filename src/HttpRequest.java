import java.io.BufferedReader;
import java.io.IOException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

public class HttpRequest {
    private final String method;
    private final String path;
    private final String version;
    private final Map<String, String> queryParams;
    private final Map<String, String> headers;

    private HttpRequest(String method, String path, String version,
                        Map<String, String> queryParams, Map<String, String> headers) {
        this.method = method;
        this.path = path;
        this.version = version;
        this.queryParams = queryParams;
        this.headers = headers;
    }

    public static HttpRequest parse(BufferedReader reader) throws IOException {
        // 1) Request line: "GET /hello?name=Ikbal HTTP/1.1"
        String requestLine = reader.readLine();
        if (requestLine == null || requestLine.isEmpty()) {
            return null;
        }

        String[] parts = requestLine.split(" ");
        if (parts.length != 3) {
            return null;
        }
        String method = parts[0];
        String fullPath = parts[1];
        String version = parts[2];

        // 2) Split path and query: "/hello" + "name=Ikbal"
        String path = fullPath;
        String query = "";
        if (fullPath.contains("?")) {
            String[] pathParts = fullPath.split("\\?", 2);
            path = pathParts[0];
            query = pathParts[1];
        }
        Map<String, String> queryParams = parseQuery(query);

        // 3) Headers: "Key: Value" (names are case-insensitive)
        Map<String, String> headers = new HashMap<>();
        String line;
        while ((line = reader.readLine()) != null && !line.isEmpty()) {
            int colon = line.indexOf(':');
            if (colon > 0) {
                String key = line.substring(0, colon).trim().toLowerCase();
                String value = line.substring(colon + 1).trim();
                headers.put(key, value);
            }
        }

        return new HttpRequest(method, path, version, queryParams, headers);
    }

    private static Map<String, String> parseQuery(String query) {
        Map<String, String> params = new HashMap<>();
        if (query.isEmpty()) {
            return params;
        }
        for (String pair : query.split("&")) {
            String[] keyValue = pair.split("=", 2);
            String key = URLDecoder.decode(keyValue[0], StandardCharsets.UTF_8);
            String value = keyValue.length > 1
                    ? URLDecoder.decode(keyValue[1], StandardCharsets.UTF_8)
                    : "";
            params.put(key, value);
        }
        return params;
    }

    public String getMethod() { return method; }
    public String getPath() { return path; }
    public String getVersion() { return version; }

    public String getQueryParam(String name, String defaultValue) {
        return queryParams.getOrDefault(name, defaultValue);
    }

    public String getHeader(String name) {
        return headers.get(name.toLowerCase());
    }
}
