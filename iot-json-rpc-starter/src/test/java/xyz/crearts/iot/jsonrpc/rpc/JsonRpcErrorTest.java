package xyz.crearts.iot.jsonrpc.rpc;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.TextNode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("JsonRpcError Tests")
class JsonRpcErrorTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    @DisplayName("Should create error with default constructor")
    void shouldCreateErrorWithDefaultConstructor() {
        // When
        JsonRpcError error = new JsonRpcError();

        // Then
        assertEquals(0, error.code);
        assertNull(error.message);
        assertNull(error.data);
    }

    @Test
    @DisplayName("Should create error with parameterized constructor")
    void shouldCreateErrorWithParameterizedConstructor() {
        // Given
        int code = -32600;
        String message = "Invalid Request";
        TextNode data = new TextNode("Additional data");

        // When
        JsonRpcError error = new JsonRpcError(code, message, data);

        // Then
        assertEquals(code, error.code);
        assertEquals(message, error.message);
        assertEquals(data, error.data);
    }

    @Test
    @DisplayName("Should have correct predefined error codes")
    void shouldHaveCorrectPredefinedErrorCodes() {
        // Then
        assertEquals(-32700, JsonRpcError.PARSE_ERROR);
        assertEquals(-32600, JsonRpcError.INVALID_REQUEST);
        assertEquals(-32601, JsonRpcError.METHOD_NOT_FOUND);
        assertEquals(-32602, JsonRpcError.INVALID_PARAMS);
        assertEquals(-32603, JsonRpcError.INTERNAL_ERROR);
    }
}