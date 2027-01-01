import com.sun.net.httpserver.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.Instant;
import java.util.*;

public class Server {
    static final Path ROOT = Path.of("public").toAbsolutePath().normalize();

    public static void main(String[] args) throws IOException {
        int port = Integer.parseInt(System.getenv().getOrDefault("PORT", "8080"));
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/api/projects", Server::projects);
        server.createContext("/api/contact", Server::contact);
        server.createContext("/", Server::files);
        server.start();
        System.out.println("Portfolio running at http://localhost:" + port);
    }

    static void projects(HttpExchange x) throws IOException {
        String json = """
            [{"name":"Spotify Clone","about":"A music player web app inspired by Spotify, with an interactive interface and music playback."},
             {"name":"Flipkart Clone","about":"An e-commerce website inspired by Flipkart, focused on frontend development and easy shopping screens."}]
            """;
        send(x, 200, "application/json", json.getBytes(StandardCharsets.UTF_8));
    }

    static void contact(HttpExchange x) throws IOException {
        if (!x.getRequestMethod().equals("POST")) { reply(x, 405, "Use POST."); return; }
        byte[] body = x.getRequestBody().readNBytes(10_001);
        if (body.length > 10_000) { reply(x, 413, "Message is too long."); return; }
        Map<String, String> form = new HashMap<>();
        try {
            for (String pair : new String(body, StandardCharsets.UTF_8).split("&")) {
                String[] kv = pair.split("=", 2);
                if (kv.length == 2) form.put(kv[0], URLDecoder.decode(kv[1], StandardCharsets.UTF_8).strip());
            }
        } catch (IllegalArgumentException e) { reply(x, 400, "The form data is invalid."); return; }
        String name = form.getOrDefault("name", ""), email = form.getOrDefault("email", ""),
               message = form.getOrDefault("message", "");
        if (name.isEmpty() || !email.matches("\\S+@\\S+\\.\\S+") || message.isEmpty()) {
            reply(x, 400, "Enter your name, a valid email and a message."); return;
        }
        String entry = "%s%nName: %s%nEmail: %s%n%s%n---%n".formatted(Instant.now(), name, email, message);
        synchronized (Server.class) {
            Files.writeString(Path.of("messages.txt"), entry, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        }
        reply(x, 200, "Message sent. Thank you!");
    }

    static void files(HttpExchange x) throws IOException {
        String p = x.getRequestURI().getPath();
        Path file = ROOT.resolve(p.equals("/") ? "index.html" : p.substring(1)).normalize();
        if (!file.startsWith(ROOT) || !Files.isRegularFile(file)) { reply(x, 404, "Page not found."); return; }
        String type = p.endsWith(".css") ? "text/css" : p.endsWith(".js") ? "text/javascript"
                    : p.endsWith(".pdf") ? "application/pdf" : "text/html";
        send(x, 200, type, Files.readAllBytes(file));
    }

    static void reply(HttpExchange x, int code, String text) throws IOException {
        send(x, code, "text/plain", text.getBytes(StandardCharsets.UTF_8));
    }

    static void send(HttpExchange x, int code, String type, byte[] data) throws IOException {
        x.getResponseHeaders().set("Content-Type", type + "; charset=utf-8");
        x.sendResponseHeaders(code, data.length);
        try (OutputStream out = x.getResponseBody()) { out.write(data); }
    }
}
