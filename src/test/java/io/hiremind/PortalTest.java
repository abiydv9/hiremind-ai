package io.hiremind;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties={
    "spring.datasource.url=${TEST_URL:jdbc:h2:mem:portal;MODE=PostgreSQL}",
    "spring.datasource.password=${TEST_PASSWORD:}",
    "spring.datasource.username=${TEST_USER:sa}",
    "spring.jpa.hibernate.ddl-auto=create-drop",
    "app.admin=test-admin-only", "app.reader=test-reader-only"
})
@AutoConfigureMockMvc
class PortalTest {
    @Autowired MockMvc http;
    @Autowired ObjectMapper mapper;

    String login(String user) throws Exception {
        var body = http.perform(post("/api/login").contentType("application/json")
            .content("{\"username\":\""+user+"\",\"password\":\"test-"+user+"-only\"}"))
            .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return "Bearer "+mapper.readTree(body).get("token").asText();
    }

    @Test void access() throws Exception {
        http.perform(get("/api/jobs")).andExpect(status().isUnauthorized());
        String reader = login("reader");
        http.perform(get("/api/jobs").header("Authorization",reader)).andExpect(status().isOk());
        http.perform(post("/api/jobs").header("Authorization",reader)).andExpect(status().isForbidden());
        http.perform(get("/v3/api-docs")).andExpect(status().isOk());
    }

    static final com.sun.net.httpserver.HttpServer stub = startStub();

    private static com.sun.net.httpserver.HttpServer startStub() {
        try {
            var server = com.sun.net.httpserver.HttpServer.create(new java.net.InetSocketAddress("127.0.0.1",0),0);
            server.createContext("/api/chat", exchange -> {
                try (exchange) {
                    var request = new String(exchange.getRequestBody().readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
                    if (!request.contains("Java developer")) {
                        exchange.sendResponseHeaders(400,-1);
                        return;
                    }
                    byte[] reply = """
                        {"model":"demo","created_at":"2025-01-01T00:00:00Z","message":{"role":"assistant","content":"Sample draft"},"done":true,"done_reason":"stop","prompt_eval_count":6,"eval_count":2}
                        """.getBytes(java.nio.charset.StandardCharsets.UTF_8);
                    exchange.getResponseHeaders().add("Content-Type","application/json");
                    exchange.sendResponseHeaders(200,reply.length);
                    exchange.getResponseBody().write(reply);
                }
            });
            server.start();
            return server;
        } catch (java.io.IOException e) {
            throw new IllegalStateException(e);
        }
    }

    @org.springframework.test.context.DynamicPropertySource
    static void configure(org.springframework.test.context.DynamicPropertyRegistry properties) {
        properties.add("spring.ai.ollama.base-url", () -> "http://127.0.0.1:"+stub.getAddress().getPort());
    }

    @org.junit.jupiter.api.AfterAll static void stopStub() { stub.stop(0); }

    @Test void aiDrafts() throws Exception {
        String token = login("admin");
        for (String task : java.util.List.of("questions","description","resume")) {
            http.perform(post("/api/ai/"+task).header("Authorization",token).contentType("application/json")
                .content("{\"text\":\"Java developer\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.draft").value("Sample draft"));
        }
    }

    @Test void workflow() throws Exception {
        String token = login("admin");
        var created = http.perform(post("/api/jobs").header("Authorization",token)
            .contentType("application/json").content("{\"title\":\"Java\",\"description\":\"REST APIs\"}"))
            .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String path = "/api/jobs/"+mapper.readTree(created).get("id").asLong();
        http.perform(put(path).header("Authorization",token).contentType("application/json")
            .content("{\"title\":\"Backend\",\"description\":\"REST APIs\"}"))
            .andExpect(jsonPath("$.title").value("Backend"));
        http.perform(delete(path).header("Authorization",token)).andExpect(status().isNoContent());
        http.perform(get(path).header("Authorization",token)).andExpect(status().isNotFound());
        http.perform(post("/api/candidates").header("Authorization",token).contentType("application/json")
            .content("{\"name\":\"Demo\",\"email\":\"demo@example.org\"}")).andExpect(status().isCreated());
        http.perform(post("/api/ai/resume").header("Authorization",token).contentType("application/json")
            .content("{\"text\":\" \"}")).andExpect(status().isBadRequest());
    }
}
