package xyz.crearts.iot.jsonrpc.rpc;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.IntNode;
import com.fasterxml.jackson.databind.node.TextNode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("JsonRpcRequest Tests")
class JsonRpcRequestTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    @DisplayName("Should create request with default jsonrpc version")
    void shouldCreateRequestWithDefaultJsonRpcVersion() {
        // Given
        JsonRpcRequest request = new JsonRpcRequest();

        // Then
        assertEquals("2.0", request.jsonrpc);
    }

    @Test
    @DisplayName("Should serialize request with all fields")
    void shouldSerializeRequestWithAllFields() throws Exception {
        // Given
        JsonRpcRequest request = new JsonRpcRequest();
        request.method = "testMethod";
        request.params = new TextNode("testParams");
        request.id = new IntNode(123);

        // When
        String json = objectMapper.writeValueAsString(request);
        JsonNode jsonNode = objectMapper.readTree(json);

        // Then
        assertEquals("2.0", jsonNode.get("jsonrpc").asText());
        assertEquals("testMethod", jsonNode.get("method").asText());
        assertEquals("testParams", jsonNode.get("params").asText());
        assertEquals(123, jsonNode.get("id").asInt());
    }

    @Test
    @DisplayName("Should serialize request without null fields")
    void shouldSerializeRequestWithoutNullFields() throws Exception {
        // Given
        JsonRpcRequest request = new JsonRpcRequest();
        request.method = "testMethod";
        // params and id are null

        // When
        String json = objectMapper.writeValueAsString(request);
        JsonNode jsonNode = objectMapper.readTree(json);

        // Then
        assertEquals("2.0", jsonNode.get("jsonrpc").asText());
        assertEquals("testMethod", jsonNode.get("method").asText());
        assertFalse(jsonNode.has("params"));
        assertFalse(jsonNode.has("id"));
    }

    @Test
    @DisplayName("Should deserialize request from JSON")
    void shouldDeserializeRequestFromJson() throws Exception {
        // Given
        String json = """
            {
                "jsonrpc": "2.0",
                "method": "testMethod",
                "params": {"key": "value"},
                "id": "test-id"
            }
            """;

        // When
        JsonRpcRequest request = objectMapper.readValue(json, JsonRpcRequest.class);

        // Then
        assertEquals("2.0", request.jsonrpc);
        assertEquals("testMethod", request.method);
        assertEquals("value", request.params.get("key").asText());
        assertEquals("test-id", request.id.asText());
    }

    @Test
    @DisplayName("Should handle notification request without id")
    void shouldHandleNotificationRequestWithoutId() throws Exception {
        // Given
        String json = """
            {
                "jsonrpc": "2.0",
                "method": "notification",
                "params": ["param1", "param2"]
            }
            """;

        // When
        JsonRpcRequest request = objectMapper.readValue(json, JsonRpcRequest.class);

        // Then
        assertEquals("2.0", request.jsonrpc);
        assertEquals("notification", request.method);
        assertTrue(request.params.isArray());
        assertEquals("param1", request.params.get(0).asText());
        assertEquals("param2", request.params.get(1).asText());
        assertNull(request.id);
    }
}
