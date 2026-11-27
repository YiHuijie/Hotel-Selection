package edu.polyu.comp5511.hotelselection.agent;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import edu.polyu.comp5511.hotelselection.service.SessionHistoryService;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.retry.support.RetryTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.net.ConnectException;
import java.net.InetSocketAddress;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:model_timeout_test;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "hotel.llm.api-key=test-key",
        "hotel.llm.model=test-model",
        "spring.ai.openai.chat.completions-path=/v1/chat/completions",
        "hotel.llm.connect-timeout=1s",
        "hotel.llm.read-timeout=250ms",
        "spring.ai.retry.max-attempts=2",
        "spring.ai.retry.backoff.initial-interval=10ms"
})
class ModelTimeoutIntegrationTest {
    private static final AtomicInteger calls = new AtomicInteger();
    private static final ExecutorService executor = Executors.newCachedThreadPool();
    private static final HttpServer server = startServer();
    private static volatile Mode mode;

    @Autowired ChatModel model;
    @Autowired ObjectMapper json;
    @Autowired RetryTemplate retry;
    @Autowired SessionHistoryService sessions;
    @Autowired MockMvc mvc;

    private enum Mode { TRANSIENT, DELAY_HEADERS, DELAY_BODY }

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("hotel.llm.base-url", () -> "http://127.0.0.1:" + server.getAddress().getPort());
    }

    @BeforeEach
    void reset() {
        calls.set(0);
        mode = Mode.TRANSIENT;
    }

    @AfterAll
    static void stopServer() {
        server.stop(0);
        executor.shutdownNow();
    }

    @Test
    void readTimeoutBeforeHeadersReturns504WithoutRetry() {
        mode = Mode.DELAY_HEADERS;
        assertReadTimeout();
    }

    @Test
    void readTimeoutDuringResponseBodyReturns504WithoutRetry() {
        mode = Mode.DELAY_BODY;
        assertReadTimeout();
    }

    @Test
    void messageEndpointReturns504OnModelTimeout() throws Exception {
        String id = sessions.create("timeout-test").sessionId();
        mode = Mode.DELAY_HEADERS;
        mvc.perform(post("/api/agent/sessions/{id}/messages", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":\"timeout-test\",\"text\":\"杭州\"}"))
                .andExpect(status().isGatewayTimeout());
        assertEquals(1, calls.get());
    }

    private void assertReadTimeout() {
        long start = System.nanoTime();
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> new ModelJsonClient(model, json).call("test", "Return JSON", Map.of(), new ModelCallCounter()));
        long elapsedMillis = (System.nanoTime() - start) / 1_000_000;

        assertEquals(HttpStatus.GATEWAY_TIMEOUT, error.getStatusCode());
        assertTrue(error.getReason().contains("超时"));
        assertEquals(1, calls.get());
        assertTrue(elapsedMillis >= 150, "Read timeout should not fire immediately");
        assertTrue(elapsedMillis < 5_000, "Timeout should return promptly");
    }

    @Test
    void connectionTimeoutIsNotRetried() {
        AtomicInteger attempts = new AtomicInteger();
        assertThrows(ResourceAccessException.class, () -> retry.execute(context -> {
            attempts.incrementAndGet();
            throw new ResourceAccessException("connect failed", new SocketTimeoutException("connect timed out"));
        }));
        assertEquals(1, attempts.get());
    }

    @Test
    void otherConnectionFailuresStillRetry() {
        AtomicInteger attempts = new AtomicInteger();
        String result = retry.execute(context -> {
            if (attempts.incrementAndGet() == 1) {
                throw new ResourceAccessException("connect failed", new ConnectException("connection refused"));
            }
            return "ok";
        });
        assertEquals("ok", result);
        assertEquals(2, attempts.get());
    }

    @Test
    void transientHttpErrorsStillRetry() {
        var result = new ModelJsonClient(model, json).call("test", "Return JSON", Map.of(), new ModelCallCounter());
        assertEquals("ok", result.path("result").asText());
        assertEquals(2, calls.get());
    }

    private static HttpServer startServer() {
        try {
            HttpServer http = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            http.setExecutor(executor);
            http.createContext("/v1/chat/completions", exchange -> {
                Mode requestMode = mode;
                int attempt = calls.incrementAndGet();
                int status = requestMode == Mode.TRANSIENT && attempt == 1 ? 503 : 200;
                String body = status == 503 ? "{\"error\":{\"message\":\"temporary failure\"}}"
                        : "{\"id\":\"test\",\"object\":\"chat.completion\",\"model\":\"test-model\","
                        + "\"choices\":[{\"index\":0,\"message\":{\"role\":\"assistant\","
                        + "\"content\":\"{\\\"result\\\":\\\"ok\\\"}\"},\"finish_reason\":\"stop\"}]}";
                byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type", "application/json");
                try {
                    if (requestMode == Mode.DELAY_BODY) {
                        exchange.sendResponseHeaders(status, 0);
                        exchange.getResponseBody().write(bytes, 0, 1);
                        exchange.getResponseBody().flush();
                    }
                    if (requestMode != Mode.TRANSIENT) Thread.sleep(1_000);
                    if (requestMode != Mode.DELAY_BODY) {
                        exchange.sendResponseHeaders(status, bytes.length);
                    }
                    exchange.getResponseBody().write(bytes, requestMode == Mode.DELAY_BODY ? 1 : 0,
                            requestMode == Mode.DELAY_BODY ? bytes.length - 1 : bytes.length);
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                } catch (IOException exception) {
                    if (requestMode == Mode.TRANSIENT) throw exception;
                } finally {
                    exchange.close();
                }
            });
            http.start();
            return http;
        } catch (IOException exception) {
            throw new IllegalStateException("Cannot start mock model server", exception);
        }
    }
}
