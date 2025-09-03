package xyz.crearts.iot.jsonrpc.rpc;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.IntNode;
import com.fasterxml.jackson.databind.node.TextNode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("JsonRpcResponse Tests")
class JsonRpcResponseTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    @DisplayName("Should create successful response")
    void shouldCreateSuccessfulResponse() {
        // Given
        JsonNode id = new IntNode(123);
        JsonNode result = new TextNode("success");

        // When
        JsonRpcResponse response = JsonRpcResponse.success(id, result);

        // Then
        assertEquals("2.0", response.jsonrpc);
        assertEquals(id, response.id);
        assertEquals(result, response.result);
        assertNull(response.error);
    }

    @Test
    @DisplayName("Should create error response")
    void shouldCreateErrorResponse() {
        // Given
        JsonNode id = new IntNode(456);
        int code = -32602;
        String message = "Invalid params";
        JsonNode data = new TextNode("Additional error info");

        // When
        JsonRpcResponse response = JsonRpcResponse.error(id, code, message, data);

        // Then
        assertEquals("2.0", response.jsonrpc);
        assertEquals(id, response.id);
        assertNull(response.result);
        assertNotNull(response.error);
        assertEquals(code, response.error.code);
        assertEquals(message, response.error.message);
        assertEquals(data, response.error.data);
    }

    @Test
    @DisplayName("Should serialize successful response")
    void shouldSerializeSuccessfulResponse() throws Exception {
        // Given
        JsonRpcResponse response = JsonRpcResponse.success(
            new IntNode(789),
            new TextNode("test result")
        );

        // When
        String json = objectMapper.writeValueAsString(response);
        JsonNode jsonNode = objectMapper.readTree(json);

        // Then
        assertEquals("2.0", jsonNode.get("jsonrpc").asText());
        assertEquals(789, jsonNode.get("id").asInt());
        assertEquals("test result", jsonNode.get("result").asText());
        assertFalse(jsonNode.has("error"));
    }

    @Test
    @DisplayName("Should serialize error response")
    void shouldSerializeErrorResponse() throws Exception {
        // Given
        JsonRpcResponse response = JsonRpcResponse.error(
            new TextNode("error-id"),
            -32601,
            "Method not found",
            null
        );

        // When
        String json = objectMapper.writeValueAsString(response);
        JsonNode jsonNode = objectMapper.readTree(json);

        // Then
        assertEquals("2.0", jsonNode.get("jsonrpc").asText());
        assertEquals("error-id", jsonNode.get("id").asText());
        assertFalse(jsonNode.has("result"));
        assertEquals(-32601, jsonNode.get("error").get("code").asInt());
        assertEquals("Method not found", jsonNode.get("error").get("message").asText());
    }

    @Test
    @DisplayName("Should deserialize successful response")
    void shouldDeserializeSuccessfulResponse() throws Exception {
        // Given
        String json = """
            {
                "jsonrpc": "2.0",
                "result": {"status": "ok"},
                "id": 1
            }
            """;

        // When
        JsonRpcResponse response = objectMapper.readValue(json, JsonRpcResponse.class);

        // Then
        assertEquals("2.0", response.jsonrpc);
        assertEquals(1, response.id.asInt());
        assertEquals("ok", response.result.get("status").asText());
        assertNull(response.error);
    }

    @Test
    @DisplayName("Should deserialize error response")
    void shouldDeserializeErrorResponse() throws Exception {
        // Given
        String json = """
            {
                "jsonrpc": "2.0",
                "error": {
                    "code": -32700,
                    "message": "Parse error",
                    "data": "Invalid JSON"
                },
                "id": null
            }
            """;

        // When
        JsonRpcResponse response = objectMapper.readValue(json, JsonRpcResponse.class);

        // Then
        assertEquals("2.0", response.jsonrpc);
        assertTrue(response.id.isNull());
        assertNull(response.result);
        assertEquals(-32700, response.error.code);
        assertEquals("Parse error", response.error.message);
        assertEquals("Invalid JSON", response.error.data.asText());
    }
}
