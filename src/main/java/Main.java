import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public class Main {

  public static void main(String[] args) {
    // You can use print statements as follows for debugging, they'll be visible
    // when running tests.
    System.out.println("Logs from your program will appear here!");

    ServerSocket serverSocket = null;
    int port = 6379;
    try {
      serverSocket = new ServerSocket(port);
      // Since the tester restarts your program quite often, setting SO_REUSEADDR
      // ensures that we don't run into 'Address already in use' errors
      serverSocket.setReuseAddress(true);
      // Wait for connection from client.
      while (true) {
        Socket clientSocket = serverSocket.accept();
        new Thread(() -> handleClient(clientSocket)).start();
      }
    } catch (IOException e) {
      System.out.println("IOException: " + e.getMessage());
    }
  }

  public static void handleClient(Socket clientSocket) {
    try (Socket socket = clientSocket) {
   BufferedReader in = new BufferedReader(
new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
OutputStream out = socket.getOutputStream();

List<String> command;
while ((command = readCommand(in)) != null) {
  if (command.isEmpty()) continue;
  out.write(handle(command).getBytes(StandardCharsets.UTF_8));
  out.flush();
    }
  } catch (IOException e) {
     System.out.println("IOException: " + e.getMessage());
   
    }
  }
  
  // Reads one RESP array, e.g. *2\r\n$4\r\nECHO\r\n$6\r\nbanana\r\n
  // Returns null when the client disconnects.
  static List<String> readCommand(BufferedReader in) throws IOException {
    String header = in.readLine();
    if (header == null || !header.startsWith("*")) return null;

    int count = Integer.parseInt(header.substring(1));
    List<String> parts = new ArrayList<>();
    for (int i = 0; i < count; i++) {
      in.readLine();             // "$4" length line, skipped
      parts.add(in.readLine());  // the value, e.g. "ECHO"
    }
    return parts;
  }

  static String handle(List<String> tokens) {
    String command = tokens.get(0);
    return switch (command.toUpperCase()) {
      case "PING" -> "+PONG\r\n";
      case "ECHO" -> {
        if (tokens.size() < 2) {
          yield "-ERR wrong number of arguments for 'echo' command\r\n";
        }
        String arg = tokens.get(1);
        int len = arg.getBytes(StandardCharsets.UTF_8).length;
        yield "$" + len + "\r\n" + arg + "\r\n";
      }
      default -> "-ERR unknown command\r\n";
    };
  }
}
