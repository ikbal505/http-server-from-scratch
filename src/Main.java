
import java.io.IOException;
import java.io.OutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

    public class Main {
        public static void main(String[] args) throws IOException {
            // 1) Yolları tanımla
            Router router = new Router();

            router.get("/", request -> HttpResponse.ok(
                    "<h1>Ana sayfa</h1><p>İkbal'in sunucusuna hoş geldin!</p>"));

            router.get("/hello", request -> {
                String name = request.getQueryParam("name", "yabancı");
                return HttpResponse.ok("<h1>Merhaba " + HttpResponse.escapeHtml(name) + "!</h1>");
            });

            router.get("/hakkimda", request -> HttpResponse.ok(
                    "<h1>Hakkımda</h1><p>Yazılım mühendisliği öğrencisiyim ve bu sunucuyu sıfırdan yazdım.</p>"));

            // 2) Kapıyı aç ve müşterileri bekle
            ServerSocket serverSocket = new ServerSocket(8080);
            System.out.println("Sunucu 8080 portunda bekliyor...");

            while (true) {
                Socket client = serverSocket.accept();
                handleClient(client, router);
            }
        }

        private static void handleClient(Socket client, Router router) {
            try (client) {
                BufferedReader reader = new BufferedReader(
                        new InputStreamReader(client.getInputStream(), StandardCharsets.UTF_8));

                HttpRequest request = HttpRequest.parse(reader);
                if (request == null) {
                    return;
                }

                HttpResponse response = router.handle(request);
                System.out.println(request.getMethod() + " " + request.getPath()
                        + " -> " + response.getStatusCode());

                response.writeTo(client.getOutputStream());
            } catch (IOException e) {
                System.out.println("Bağlantı hatası: " + e.getMessage());
            }
        }
    }