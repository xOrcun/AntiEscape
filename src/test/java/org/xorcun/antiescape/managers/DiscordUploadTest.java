package org.xorcun.antiescape.managers;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The transcript file upload, against a local server standing in for the Discord webhook. */
class DiscordUploadTest {

    private HttpServer server;
    private final AtomicReference<String> contentType = new AtomicReference<>();
    private final AtomicReference<String> body = new AtomicReference<>();

    @BeforeEach
    void start() throws Exception {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/webhook", exchange -> {
            contentType.set(exchange.getRequestHeaders().getFirst("Content-Type"));
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            try (InputStream in = exchange.getRequestBody()) {
                byte[] buffer = new byte[4096];
                int n;
                while ((n = in.read(buffer)) != -1) out.write(buffer, 0, n);
            }
            body.set(new String(out.toByteArray(), StandardCharsets.UTF_8));
            exchange.sendResponseHeaders(200, -1);
            exchange.close();
        });
        server.start();
    }

    @AfterEach
    void stop() {
        server.stop(0);
    }

    @Test
    void sendsPayloadAndFileAsMultipart() throws Exception {
        String url = "http://127.0.0.1:" + server.getAddress().getPort() + "/webhook";
        String payload = "{\"content\":\"📄 Kontrol dökümü: **Steve**\",\"allowed_mentions\":{\"parse\":[]}}";
        String text = "[14:02:30] Orcun: AnyDesk kodunu at — ğüşıöç\n[14:03:05] Steve: R&D \"tırnak\"\n";

        int status = DiscordManager.postMultipart(url, payload, "Ste\"ve\r\n-1.txt", text.getBytes(StandardCharsets.UTF_8));

        assertEquals(200, status);
        assertTrue(contentType.get().startsWith("multipart/form-data; boundary="), contentType.get());
        String boundary = contentType.get().substring(contentType.get().indexOf('=') + 1);
        String[] parts = body.get().split("--" + boundary);
        // "", payload part, file part, "--\r\n"
        assertEquals(4, parts.length, body.get());
        assertTrue(parts[1].contains("name=\"payload_json\"") && parts[1].contains(payload));
        assertTrue(parts[2].contains("name=\"files[0]\"; filename=\"Steve-1.txt\""), "file name cleaned: " + parts[2]);
        assertTrue(parts[2].endsWith("\r\n\r\n" + text + "\r\n"), "file bytes exact, UTF-8");
        assertEquals("--\r\n", parts[3]);
    }
}
