package xyz.crearts.iot.jsonrpc.rpc;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.TextNode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("JsonRpcHandler Tests")
class JsonRpcHandlerTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    @DisplayName("Should handle request and return response")
    void shouldHandleRequestAndReturnResponse() throws Exception {
        // Given
        JsonRpcHandler handler = params -> new TextNode("test response");
        JsonNode params = new TextNode("test params");

        // When
        JsonNode result = handler.handle(params);

        // Then
        assertNotNull(result);
        assertEquals("test response", result.asText());
    }

    @Test
    @DisplayName("Should handle null parameters")
    void shouldHandleNullParameters() throws Exception {
        // Given
        JsonRpcHandler handler = params -> {
            if (params == null) {
                return new TextNode("null received");
            }
            return new TextNode("params received");
        };

        // When
        JsonNode result = handler.handle(null);

        // Then
        assertNotNull(result);
        assertEquals("null received", result.asText());
    }

    @Test
    @DisplayName("Should handle exception")
    void shouldHandleException() {
        // Given
        JsonRpcHandler handler = params -> {
            throw new RuntimeException("Test exception");
        };

        // When & Then
        assertThrows(Exception.class, () -> handler.handle(new TextNode("test")));
    }
}