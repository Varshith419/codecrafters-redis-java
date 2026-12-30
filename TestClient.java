import java.io.*;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

public class TestClient {
  public static void main(String[] args) throws IOException {
    try (Socket socket = new Socket("localhost", 6379)) {
      BufferedReader in = new BufferedReader(
          new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
      OutputStream out = socket.getOutputStream();

      send(out, in, "RPUSH", "fruits", "apple");
      send(out, in, "RPUSH", "fruits", "banana");
    }
  }

  static void send(OutputStream out, BufferedReader in, String... parts) throws IOException {
    StringBuilder request = new StringBuilder("*" + parts.length + "\r\n");
    for (String part : parts) {
      int length = part.getBytes(StandardCharsets.UTF_8).length;
      request.append("$" + length + "\r\n" + part + "\r\n");
    }
    out.write(request.toString().getBytes(StandardCharsets.UTF_8));
    out.flush();
    System.out.println(String.join(" ", parts) + "  ->  " + in.readLine());
  }
}