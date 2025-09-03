package xyz.crearts.iot.jsonrpc.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.*;
import org.springframework.test.context.TestPropertySource;
import xyz.crearts.iot.jsonrpc.config.JsonRpcAutoConfiguration;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(
    classes = JsonRpcAutoConfiguration.class,
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT
)
@TestPropertySource(properties = {
    "jsonrpc.http.enabled=true",
    "jsonrpc.http.endpoint=/api/jsonrpc"
})
class JsonRpcIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void shouldHandleHttpPingRequest() throws Exception {
        // Given
        String url = "http://localhost:" + port + "/api/jsonrpc";

        ObjectNode request = objectMapper.createObjectNode();
        request.put("jsonrpc", "2.0");
        request.put("method", "ping");
        request.put("id", 1);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<String> entity = new HttpEntity<>(objectMapper.writeValueAsString(request), headers);

        // When
        ResponseEntity<String> response = restTemplate.postForEntity(url, entity, String.class);

        // Then
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());

        JsonNode responseJson = objectMapper.readTree(response.getBody());
        assertEquals("2.0", responseJson.get("jsonrpc").asText());
        assertEquals("pong", responseJson.get("result").asText());
        assertEquals(1, responseJson.get("id").asInt());
    }

    @Test
    void shouldHandleHttpEchoRequest() throws Exception {
        // Given
        String url = "http://localhost:" + port + "/api/jsonrpc";

        ObjectNode params = objectMapper.createObjectNode();
        params.put("test", "value");

        ObjectNode request = objectMapper.createObjectNode();
        request.put("jsonrpc", "2.0");
        request.put("method", "echo");
        request.set("params", params);
        request.put("id", 1);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<String> entity = new HttpEntity<>(objectMapper.writeValueAsString(request), headers);

        // When
        ResponseEntity<String> response = restTemplate.postForEntity(url, entity, String.class);

        // Then
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());

        JsonNode responseJson = objectMapper.readTree(response.getBody());
        assertEquals("2.0", responseJson.get("jsonrpc").asText());
        assertEquals("value", responseJson.get("result").get("test").asText());
        assertEquals(1, responseJson.get("id").asInt());
    }

    @Test
    void shouldHandleNotificationRequest() throws Exception {
        // Given
        String url = "http://localhost:" + port + "/api/jsonrpc";

        ObjectNode request = objectMapper.createObjectNode();
        request.put("jsonrpc", "2.0");
        request.put("method", "ping");
        // No ID = notification

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<String> entity = new HttpEntity<>(objectMapper.writeValueAsString(request), headers);

        // When
        ResponseEntity<String> response = restTemplate.postForEntity(url, entity, String.class);

        // Then
        assertEquals(HttpStatus.NO_CONTENT, response.getStatusCode());
        assertNull(response.getBody());
    }

    @Test
    void shouldHandleMethodNotFoundError() throws Exception {
        // Given
        String url = "http://localhost:" + port + "/api/jsonrpc";

        ObjectNode request = objectMapper.createObjectNode();
        request.put("jsonrpc", "2.0");
        request.put("method", "unknown.method");
        request.put("id", 1);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<String> entity = new HttpEntity<>(objectMapper.writeValueAsString(request), headers);

        // When
        ResponseEntity<String> response = restTemplate.postForEntity(url, entity, String.class);

        // Then
        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertNotNull(response.getBody());

        JsonNode responseJson = objectMapper.readTree(response.getBody());
        assertEquals("2.0", responseJson.get("jsonrpc").asText());
        assertEquals(-32601, responseJson.get("error").get("code").asInt());
        assertEquals("Method not found", responseJson.get("error").get("message").asText());
        assertEquals(1, responseJson.get("id").asInt());
    }

    @Test
    void shouldHandleBatchRequest() throws Exception {
        // Given
        String url = "http://localhost:" + port + "/api/jsonrpc";

        String batchRequest = """
            [
                {"jsonrpc": "2.0", "method": "ping", "id": 1},
                {"jsonrpc": "2.0", "method": "echo", "params": {"test": "batch"}, "id": 2}
            ]
            """;

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<String> entity = new HttpEntity<>(batchRequest, headers);

        // When
        ResponseEntity<String> response = restTemplate.postForEntity(url, entity, String.class);

        // Then
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());

        JsonNode responseJson = objectMapper.readTree(response.getBody());
        assertTrue(responseJson.isArray());
        assertEquals(2, responseJson.size());

        // First response
        JsonNode response1 = responseJson.get(0);
        assertEquals("2.0", response1.get("jsonrpc").asText());
        assertEquals("pong", response1.get("result").asText());
        assertEquals(1, response1.get("id").asInt());

        // Second response
        JsonNode response2 = responseJson.get(1);
        assertEquals("2.0", response2.get("jsonrpc").asText());
        assertEquals("batch", response2.get("result").get("test").asText());
        assertEquals(2, response2.get("id").asInt());
    }

    @Test
    void shouldHandleInvalidJson() throws Exception {
        // Given
        String url = "http://localhost:" + port + "/api/jsonrpc";
        String invalidJson = "{ invalid json }";

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<String> entity = new HttpEntity<>(invalidJson, headers);

        // When
        ResponseEntity<String> response = restTemplate.postForEntity(url, entity, String.class);

        // Then
        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertNotNull(response.getBody());

        JsonNode responseJson = objectMapper.readTree(response.getBody());
        assertEquals("2.0", responseJson.get("jsonrpc").asText());
        assertEquals(-32700, responseJson.get("error").get("code").asInt());
        assertEquals("Parse error", responseJson.get("error").get("message").asText());
    }
}
