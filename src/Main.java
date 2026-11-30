import java.io.IOException;
import java.io.OutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;


public class Main{
    static void main() throws IOException{
        ServerSocket serverSocket= new ServerSocket (8080);
        System.out.println("sunucu 8080 portunda bekliyor...");

        while(true) {

            Socket client = serverSocket.accept();// burası önemli bu satırda durup bekler blocking call denir
            System.out.println("biri bağlandı!" + client.getInetAddress());
            

        BufferedReader reader = new BufferedReader(
                new InputStreamReader(client.getInputStream()));

        String line;
        while ((line = reader.readLine()) != null && !line.isEmpty()) {
            System.out.println(line);

        }

        String body = "<h1>Merhaba İkbal!</h1>";
        byte[] bodyBytes = body.getBytes(StandardCharsets.UTF_8);

        String headers =
                "HTTP/1.1 200 OK\r\n" +
                        "Content-Type: text/html; charset=UTF-8\r\n" +
                        "Content-Length: " + bodyBytes.length + "\r\n" +
                        "\r\n";

        OutputStream out = client.getOutputStream();
        out.write(headers.getBytes(StandardCharsets.UTF_8));
        out.write(bodyBytes);
        out.flush();
        client.close();

    }
}}