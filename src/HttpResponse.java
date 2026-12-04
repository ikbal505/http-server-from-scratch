import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

/**
 * An HTTP response: status line, a few headers and a body.
 */
public class HttpResponse {
    private static final String HTML = "text/html; charset=UTF-8";
    private static final String JSON = "application/json; charset=UTF-8";

    private final int statusCode;
    private final String statusText;
    private final String contentType;
    private final String body;

    public HttpResponse(int statusCode, String statusText, String contentType, String body) {
        this.statusCode = statusCode;
        this.statusText = statusText;
        this.contentType = contentType;
        this.body = body;
    }

    // ---- Shortcuts (static factory methods) ----

    public static HttpResponse ok(String html) {
        return new HttpResponse(200, "OK", HTML, html);
    }

    public static HttpResponse json(String json) {
        return new HttpResponse(200, "OK", JSON, json);
    }

    public static HttpResponse notFound() {
        return new HttpResponse(404, "Not Found", HTML, "<h1>404</h1><p>Böyle bir sayfa yok 😢</p>");
    }

    public static HttpResponse methodNotAllowed() {
        return new HttpResponse(405, "Method Not Allowed", HTML, "<h1>405</h1><p>Bu method desteklenmiyor.</p>");
    }

    public static HttpResponse serverError() {
        return new HttpResponse(500, "Internal Server Error", HTML, "<h1>500</h1><p>Sunucuda bir şeyler ters gitti.</p>");
    }

    // ---- Writing to the socket ----

    public void writeTo(OutputStream out) throws IOException {
        // Content-Length counts BYTES, not characters ("İ" is 2 bytes in UTF-8)
        byte[] bodyBytes = body.getBytes(StandardCharsets.UTF_8);
        String headers =
                "HTTP/1.1 " + statusCode + " " + statusText + "\r\n" +
                "Content-Type: " + contentType + "\r\n" +
                "Content-Length: " + bodyBytes.length + "\r\n" +
                "Connection: close\r\n" +
                "\r\n";
        out.write(headers.getBytes(StandardCharsets.UTF_8));
        out.write(bodyBytes);
        out.flush();
    }

    // ---- Helpers ----

    /** Makes user input safe to put inside HTML (prevents XSS). */
    public static String escapeHtml(String text) {
        return text.replace("&", "&amp;")
                   .replace("<", "&lt;")
                   .replace(">", "&gt;")
                   .replace("\"", "&quot;")
                   .replace("'", "&#39;");
    }

    public int getStatusCode() {
        return statusCode;
    }
}
