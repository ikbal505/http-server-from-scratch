import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public class Main {
    private static final int PORT = 8080;
    private static final int THREAD_COUNT = 10;
    private static final int READ_TIMEOUT_MS = 10_000;

    public static void main(String[] args) throws IOException {
        Router router = createRouter();

        // A fixed pool of worker threads: the "employees" of our shop
        ExecutorService pool = Executors.newFixedThreadPool(THREAD_COUNT);

        try (ServerSocket serverSocket = new ServerSocket(PORT)) {
            // Ctrl+C / Stop button: let running requests finish, then exit
            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                System.out.println("Shutting down...");
                pool.shutdown();
                try {
                    if (!pool.awaitTermination(5, TimeUnit.SECONDS)) {
                        pool.shutdownNow();
                    }
                } catch (InterruptedException e) {
                    pool.shutdownNow();
                }
            }));

            System.out.println("Server running on http://localhost:" + PORT
                    + " with " + THREAD_COUNT + " worker threads");

            while (true) {
                // The main thread ONLY accepts connections...
                Socket client = serverSocket.accept();
                // ...and hands each one to a worker, then goes back to the door
                pool.submit(() -> handleClient(client, router));
            }
        }
    }

    private static Router createRouter() {
        Router router = new Router();

        router.get("/", request -> HttpResponse.ok("""
                <h1>Ana sayfa</h1>
                <p>İkbal'in sıfırdan yazılmış HTTP sunucusuna hoş geldin!</p>
                <ul>
                  <li><a href="/hello?name=İkbal">/hello?name=İkbal</a></li>
                  <li><a href="/hakkimda">/hakkimda</a></li>
                  <li><a href="/api/time">/api/time</a> (JSON)</li>
                  <li><a href="/api/hello?name=İkbal">/api/hello?name=İkbal</a> (JSON)</li>
                  <li><a href="/slow">/slow</a> (5 saniye bekler)</li>
                </ul>
                """));

        router.get("/hello", request -> {
            String name = request.getQueryParam("name", "yabancı");
            return HttpResponse.ok("<h1>Merhaba " + HttpResponse.escapeHtml(name) + "!</h1>");
        });

        router.get("/hakkimda", request -> HttpResponse.ok(
                "<h1>Hakkımda</h1><p>Yazılım mühendisliği öğrencisiyim ve bu sunucuyu sıfırdan yazdım.</p>"));

        router.get("/api/time", request -> {
            ZonedDateTime now = ZonedDateTime.now(ZoneId.of("Europe/Istanbul"));
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("time", now.format(DateTimeFormatter.ISO_OFFSET_DATE_TIME));
            data.put("timezone", "Europe/Istanbul");
            data.put("unix", now.toEpochSecond());
            return HttpResponse.json(Json.object(data));
        });

        router.get("/api/hello", request -> {
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("message", "Merhaba " + request.getQueryParam("name", "yabancı") + "!");
            return HttpResponse.json(Json.object(data));
        });

        // Simulates a slow operation (e.g. a heavy database query)
        router.get("/slow", request -> {
            try {
                Thread.sleep(5_000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            return HttpResponse.ok("<h1>Nihayet bitti! 🐢</h1><p>Bu sayfa 5 saniye sürdü.</p>");
        });

        return router;
    }

    private static void handleClient(Socket client, Router router) {
        try (client) {
            // A client that connects but never sends anything must not block a worker forever
            client.setSoTimeout(READ_TIMEOUT_MS);

            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(client.getInputStream(), StandardCharsets.UTF_8));

            HttpRequest request = HttpRequest.parse(reader);
            if (request == null) {
                return; // empty connection (browsers sometimes open one "just in case")
            }

            long start = System.currentTimeMillis();
            HttpResponse response = router.handle(request);
            response.writeTo(client.getOutputStream());
            long elapsed = System.currentTimeMillis() - start;

            System.out.printf("[%s] %s %s -> %d (%d ms)%n",
                    Thread.currentThread().getName(),
                    request.getMethod(), request.getPath(),
                    response.getStatusCode(), elapsed);
        } catch (SocketTimeoutException e) {
            System.out.println("Client was too slow, connection closed");
        } catch (IOException e) {
            System.out.println("Connection error: " + e.getMessage());
        }
    }
}
