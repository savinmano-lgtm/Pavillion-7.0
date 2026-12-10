package com.pavilion.scorer;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * A tiny web server that lives inside the scorer app. It serves the big-screen
 * scoreboard page and the latest scoreboard data, so the scoreboard can be
 * opened in any browser: Chrome or Samsung Internet on the DeX screen
 * (http://localhost:PORT) or a TV/other device on the same Wi-Fi.
 */
final class ScoreboardServer {

    interface Assets {
        byte[] read(String name) throws IOException;
    }

    private static ScoreboardServer instance;

    private final Assets assets;
    private ServerSocket server;
    private volatile String latest = "";
    private int port = 0;
    private final ExecutorService pool = Executors.newCachedThreadPool(r -> {
        Thread t = new Thread(r, "pavilion-sb");
        t.setDaemon(true);
        return t;
    });

    private ScoreboardServer(Assets assets) {
        this.assets = assets;
    }

    static synchronized ScoreboardServer start(Assets assets) {
        if (instance == null) {
            ScoreboardServer s = new ScoreboardServer(assets);
            s.open();
            instance = s;
        }
        return instance;
    }

    static synchronized ScoreboardServer get() {
        return instance;
    }

    void update(String json) {
        latest = json == null ? "" : json;
    }

    /** The port in use, or 0 if the server could not start. */
    int port() {
        return port;
    }

    private void open() {
        for (int p = 8080; p <= 8090; p++) {
            try {
                server = new ServerSocket(p, 16);
                port = p;
                break;
            } catch (IOException e) {
                // Port busy: try the next one.
            }
        }
        if (server == null) return;
        Thread t = new Thread(this::loop, "pavilion-sb-accept");
        t.setDaemon(true);
        t.start();
    }

    private void loop() {
        while (!server.isClosed()) {
            try {
                final Socket s = server.accept();
                pool.execute(() -> handle(s));
            } catch (IOException e) {
                if (server.isClosed()) return;
            }
        }
    }

    private void handle(Socket socket) {
        try (Socket c = socket) {
            c.setSoTimeout(5000);
            BufferedReader in = new BufferedReader(
                    new InputStreamReader(c.getInputStream(), StandardCharsets.ISO_8859_1));
            String line = in.readLine();
            if (line == null) return;
            String h;
            while ((h = in.readLine()) != null && !h.isEmpty()) {
                // Skip the request headers.
            }
            String[] parts = line.split(" ");
            String path = parts.length > 1 ? parts[1] : "/";
            int q = path.indexOf('?');
            if (q >= 0) path = path.substring(0, q);
            OutputStream out = c.getOutputStream();
            if (path.equals("/state")) {
                send(out, 200, "application/json; charset=utf-8",
                        latest.getBytes(StandardCharsets.UTF_8));
            } else if (path.equals("/") || path.equals("/scoreboard.html")) {
                try {
                    send(out, 200, "text/html; charset=utf-8", assets.read("scoreboard.html"));
                } catch (IOException e) {
                    send(out, 500, "text/plain; charset=utf-8",
                            "Scoreboard page missing".getBytes(StandardCharsets.UTF_8));
                }
            } else {
                send(out, 404, "text/plain; charset=utf-8",
                        "Not found".getBytes(StandardCharsets.UTF_8));
            }
        } catch (IOException ignored) {
            // The browser went away; nothing to do.
        }
    }

    private static void send(OutputStream out, int code, String type, byte[] body) throws IOException {
        String status = code == 200 ? "OK" : code == 404 ? "Not Found" : "Error";
        String head = "HTTP/1.1 " + code + " " + status + "\r\n"
                + "Content-Type: " + type + "\r\n"
                + "Content-Length: " + body.length + "\r\n"
                + "Cache-Control: no-store\r\n"
                + "Access-Control-Allow-Origin: *\r\n"
                + "Connection: close\r\n\r\n";
        out.write(head.getBytes(StandardCharsets.ISO_8859_1));
        out.write(body);
        out.flush();
    }

    /** Wi-Fi / network addresses of this phone, for opening the scoreboard from another device. */
    static List<String> lanAddresses() {
        List<String> r = new ArrayList<>();
        try {
            for (NetworkInterface ni : Collections.list(NetworkInterface.getNetworkInterfaces())) {
                if (!ni.isUp() || ni.isLoopback()) continue;
                for (InetAddress a : Collections.list(ni.getInetAddresses())) {
                    if (a instanceof Inet4Address && a.isSiteLocalAddress()) r.add(a.getHostAddress());
                }
            }
        } catch (IOException e) {
            // No network information available.
        }
        return r;
    }
}
