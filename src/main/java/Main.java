import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class Main {
  static final Map<String, String> store = new ConcurrentHashMap<>();  
  static final Map<String, Long> expiry = new ConcurrentHashMap<>();
  static final Map<String, List<String>> lists = new ConcurrentHashMap<>();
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
            case "SET" -> {
        if (tokens.size() < 3) {
          yield "-ERR wrong number of arguments for 'set' command\r\n";
        }
        String key = tokens.get(1);
        store.put(key, tokens.get(2));

        if (tokens.size() >= 5 && tokens.get(3).equalsIgnoreCase("PX")) {
          long ms = Long.parseLong(tokens.get(4));
          expiry.put(key, System.currentTimeMillis() + ms);
        } else {
          expiry.remove(key);   // a plain SET clears any old expiry
        }
        yield "+OK\r\n";
      }
           case "GET" -> {
        if (tokens.size() < 2) {
          yield "-ERR wrong number of arguments for 'get' command\r\n";
        }
        String key = tokens.get(1);

        Long expiresAt = expiry.get(key);
        if (expiresAt != null && System.currentTimeMillis() > expiresAt) {
          store.remove(key);
          expiry.remove(key);
          yield "$-1\r\n";
        }

        String value = store.get(key);
        if (value == null) {
          yield "$-1\r\n";
        }
        int len = value.getBytes(StandardCharsets.UTF_8).length;
        yield "$" + len + "\r\n" + value + "\r\n";
      }
            case "RPUSH" -> {
        if (tokens.size() < 3) {
          yield "-ERR wrong number of arguments for 'rpush' command\r\n";
        }
        String key = tokens.get(1);
        int[] length = new int[1];
        lists.compute(key, (k, list) -> {
          if (list == null) list = new ArrayList<>();
          list.addAll(tokens.subList(2, tokens.size()));
          length[0] = list.size();
          return list;
        });

        yield ":" + length[0] + "\r\n";
      }
      case "LRANGE" -> {
  if (tokens.size() < 4) {
    yield "-ERR wrong number of arguments for 'lrange' command\r\n";
  }
  String key = tokens.get(1);
  int start = Integer.parseInt(tokens.get(2));
  int stop = Integer.parseInt(tokens.get(3));

  // Copy the wanted range while holding the same per-key lock RPUSH uses
  List<String> result = new ArrayList<>();
  lists.computeIfPresent(key, (k, list) -> {
    int end = Math.min(stop, list.size() - 1);
    if (start <= end) {
      result.addAll(list.subList(start, end + 1));  // end + 1: subList excludes it
    }
    return list;
  });

  StringBuilder reply = new StringBuilder("*" + result.size() + "\r\n");
  for (String item : result) {
    int len = item.getBytes(StandardCharsets.UTF_8).length;
    reply.append("$" + len + "\r\n" + item + "\r\n");
  }
  yield reply.toString();
}
      default -> "-ERR unknown command\r\n";
    };
  }
}
