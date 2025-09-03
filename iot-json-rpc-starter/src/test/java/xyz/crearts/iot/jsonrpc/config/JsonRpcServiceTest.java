package xyz.crearts.iot.jsonrpc.config;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.IntNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.databind.node.TextNode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import xyz.crearts.iot.jsonrpc.rpc.JsonRpcDispatcher;
import xyz.crearts.iot.jsonrpc.rpc.JsonRpcHandler;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("JsonRpcService Tests")
class JsonRpcServiceTest {

    @Mock
    private JsonRpcDispatcher dispatcher;

    private ObjectMapper objectMapper;
    private JsonRpcService jsonRpcService;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        jsonRpcService = new JsonRpcService(dispatcher, objectMapper);
    }

    @Test
    @DisplayName("Should process valid request successfully")
    void shouldProcessValidRequestSuccessfully() throws Exception {
        // Given
        String methodName = "test.method";
        JsonRpcHandler mockHandler = mock(JsonRpcHandler.class);
        when(dispatcher.get(methodName)).thenReturn(mockHandler);
        when(mockHandler.handle(any())).thenReturn(new TextNode("success"));

        ObjectNode request = objectMapper.createObjectNode();
        request.put("jsonrpc", "2.0");
        request.put("method", methodName);
        request.put("id", 1);

        // When
        JsonNode response = jsonRpcService.processRequest(request);

        // Then
        assertNotNull(response);
        assertEquals("2.0", response.get("jsonrpc").asText());
        assertEquals("success", response.get("result").asText());
        assertEquals(1, response.get("id").asInt());
        assertNull(response.get("error"));

        verify(dispatcher).get(methodName);
        verify(mockHandler).handle(null);
    }

    @Test
    @DisplayName("Should process request with parameters successfully")
    void shouldProcessRequestWithParametersSuccessfully() throws Exception {
        // Given
        String methodName = "test.method";
        JsonRpcHandler mockHandler = mock(JsonRpcHandler.class);
        when(dispatcher.get(methodName)).thenReturn(mockHandler);
        when(mockHandler.handle(any())).thenReturn(new TextNode("param_processed"));

        ObjectNode params = objectMapper.createObjectNode();
        params.put("param1", "value1");

        ObjectNode request = objectMapper.createObjectNode();
        request.put("jsonrpc", "2.0");
        request.put("method", methodName);
        request.set("params", params);
        request.put("id", 1);

        // When
        JsonNode response = jsonRpcService.processRequest(request);

        // Then
        assertNotNull(response);
        assertEquals("2.0", response.get("jsonrpc").asText());
        assertEquals("param_processed", response.get("result").asText());
        assertEquals(1, response.get("id").asInt());

        verify(mockHandler).handle(params);
    }

    @Test
    @DisplayName("Should process notification without returning response")
    void shouldProcessNotificationWithoutReturningResponse() throws Exception {
        // Given
        String methodName = "test.notification";
        JsonRpcHandler mockHandler = mock(JsonRpcHandler.class);
        when(dispatcher.get(methodName)).thenReturn(mockHandler);

        ObjectNode request = objectMapper.createObjectNode();
        request.put("jsonrpc", "2.0");
        request.put("method", methodName);
        // No ID field = notification

        // When
        JsonNode response = jsonRpcService.processRequest(request);

        // Then
        assertNull(response);
        verify(dispatcher).get(methodName);
        verify(mockHandler).handle(null);
    }

    @Test
    @DisplayName("Should return error for method not found")
    void shouldReturnErrorForMethodNotFound() {
        // Given
        String methodName = "unknown.method";
        when(dispatcher.get(methodName)).thenReturn(null);

        ObjectNode request = objectMapper.createObjectNode();
        request.put("jsonrpc", "2.0");
        request.put("method", methodName);
        request.put("id", 1);

        // When
        JsonNode response = jsonRpcService.processRequest(request);

        // Then
        assertNotNull(response);
        assertEquals("2.0", response.get("jsonrpc").asText());
        assertEquals(1, response.get("id").asInt());
        assertNotNull(response.get("error"));
        assertEquals(-32601, response.get("error").get("code").asInt());
        assertEquals("Method not found", response.get("error").get("message").asText());
        assertNull(response.get("result"));
    }

    @Test
    @DisplayName("Should ignore notification for method not found")
    void shouldIgnoreNotificationForMethodNotFound() {
        // Given
        String methodName = "unknown.method";
        when(dispatcher.get(methodName)).thenReturn(null);

        ObjectNode request = objectMapper.createObjectNode();
        request.put("jsonrpc", "2.0");
        request.put("method", methodName);
        // No ID = notification

        // When
        JsonNode response = jsonRpcService.processRequest(request);

        // Then
        assertNull(response);
    }

    @Test
    @DisplayName("Should return error for invalid request structure")
    void shouldReturnErrorForInvalidRequestStructure() {
        // Given - request without jsonrpc field
        ObjectNode request = objectMapper.createObjectNode();
        request.put("method", "test.method");
        request.put("id", 1);

        // When
        JsonNode response = jsonRpcService.processRequest(request);

        // Then
        assertNotNull(response);
        assertEquals("2.0", response.get("jsonrpc").asText());
        assertEquals(1, response.get("id").asInt());
        assertNotNull(response.get("error"));
        assertEquals(-32600, response.get("error").get("code").asInt());
        assertEquals("Invalid Request", response.get("error").get("message").asText());
    }

    @Test
    @DisplayName("Should ignore invalid notification")
    void shouldIgnoreInvalidNotification() {
        // Given - invalid notification without jsonrpc field
        ObjectNode request = objectMapper.createObjectNode();
        request.put("method", "test.method");
        // No ID = notification

        // When
        JsonNode response = jsonRpcService.processRequest(request);

        // Then
        assertNull(response);
    }

    @Test
    @DisplayName("Should return error for wrong jsonrpc version")
    void shouldReturnErrorForWrongJsonrpcVersion() {
        // Given
        ObjectNode request = objectMapper.createObjectNode();
        request.put("jsonrpc", "1.0"); // Wrong version
        request.put("method", "test.method");
        request.put("id", 1);

        // When
        JsonNode response = jsonRpcService.processRequest(request);

        // Then
        assertNotNull(response);
        assertEquals(-32600, response.get("error").get("code").asInt());
        assertEquals("Invalid Request", response.get("error").get("message").asText());
    }

    @Test
    @DisplayName("Should return error for missing method field")
    void shouldReturnErrorForMissingMethodField() {
        // Given
        ObjectNode request = objectMapper.createObjectNode();
        request.put("jsonrpc", "2.0");
        // Missing method field
        request.put("id", 1);

        // When
        JsonNode response = jsonRpcService.processRequest(request);

        // Then
        assertNotNull(response);
        assertEquals(-32600, response.get("error").get("code").asInt());
        assertEquals("Invalid Request", response.get("error").get("message").asText());
    }

    @Test
    @DisplayName("Should return error for invalid params type")
    void shouldReturnErrorForInvalidParamsType() {
        // Given
        ObjectNode request = objectMapper.createObjectNode();
        request.put("jsonrpc", "2.0");
        request.put("method", "test.method");
        request.put("params", "invalid_params"); // Should be object or array
        request.put("id", 1);

        // When
        JsonNode response = jsonRpcService.processRequest(request);

        // Then
        assertNotNull(response);
        assertEquals(-32600, response.get("error").get("code").asInt());
        assertEquals("Invalid Request", response.get("error").get("message").asText());
    }

    @Test
    @DisplayName("Should handle handler throwing IllegalArgumentException")
    void shouldHandleHandlerThrowingIllegalArgumentException() throws Exception {
        // Given
        String methodName = "test.method";
        JsonRpcHandler mockHandler = mock(JsonRpcHandler.class);
        when(dispatcher.get(methodName)).thenReturn(mockHandler);
        when(mockHandler.handle(any())).thenThrow(new IllegalArgumentException("Invalid parameter"));

        ObjectNode request = objectMapper.createObjectNode();
        request.put("jsonrpc", "2.0");
        request.put("method", methodName);
        request.put("id", 1);

        // When
        JsonNode response = jsonRpcService.processRequest(request);

        // Then
        assertNotNull(response);
        assertEquals(-32602, response.get("error").get("code").asInt());
        assertTrue(response.get("error").get("message").asText().contains("Invalid parameter"));
    }

    @Test
    @DisplayName("Should handle handler throwing generic exception")
    void shouldHandleHandlerThrowingGenericException() throws Exception {
        // Given
        String methodName = "test.method";
        JsonRpcHandler mockHandler = mock(JsonRpcHandler.class);
        when(dispatcher.get(methodName)).thenReturn(mockHandler);
        when(mockHandler.handle(any())).thenThrow(new RuntimeException("Internal error"));

        ObjectNode request = objectMapper.createObjectNode();
        request.put("jsonrpc", "2.0");
        request.put("method", methodName);
        request.put("id", 1);

        // When
        JsonNode response = jsonRpcService.processRequest(request);

        // Then
        assertNotNull(response);
        assertEquals(-32603, response.get("error").get("code").asInt());
        assertEquals("Internal error", response.get("error").get("message").asText());
    }

    @Test
    @DisplayName("Should ignore notification with handler exception")
    void shouldIgnoreNotificationWithHandlerException() throws Exception {
        // Given
        String methodName = "test.notification";
        JsonRpcHandler mockHandler = mock(JsonRpcHandler.class);
        when(dispatcher.get(methodName)).thenReturn(mockHandler);
        when(mockHandler.handle(any())).thenThrow(new RuntimeException("Error"));

        ObjectNode request = objectMapper.createObjectNode();
        request.put("jsonrpc", "2.0");
        request.put("method", methodName);
        // No ID = notification

        // When
        JsonNode response = jsonRpcService.processRequest(request);

        // Then
        assertNull(response);
    }

    @Test
    @DisplayName("Should accept various ID types")
    void shouldAcceptVariousIdTypes() throws Exception {
        // Given
        JsonRpcHandler mockHandler = mock(JsonRpcHandler.class);
        when(dispatcher.get(any())).thenReturn(mockHandler);
        when(mockHandler.handle(any())).thenReturn(new TextNode("result"));

        // Test with string ID
        ObjectNode request1 = objectMapper.createObjectNode();
        request1.put("jsonrpc", "2.0");
        request1.put("method", "test");
        request1.put("id", "string-id");

        JsonNode response1 = jsonRpcService.processRequest(request1);
        assertEquals("string-id", response1.get("id").asText());

        // Test with number ID
        ObjectNode request2 = objectMapper.createObjectNode();
        request2.put("jsonrpc", "2.0");
        request2.put("method", "test");
        request2.put("id", 42);

        JsonNode response2 = jsonRpcService.processRequest(request2);
        assertEquals(42, response2.get("id").asInt());

        // Test with null ID
        ObjectNode request3 = objectMapper.createObjectNode();
        request3.put("jsonrpc", "2.0");
        request3.put("method", "test");
        request3.set("id", objectMapper.nullNode());

        JsonNode response3 = jsonRpcService.processRequest(request3);
        assertTrue(response3.get("id").isNull());
    }

    @Test
    @DisplayName("Should provide access to dispatcher")
    void shouldProvideAccessToDispatcher() {
        // When
        JsonRpcDispatcher result = jsonRpcService.getDispatcher();

        // Then
        assertEquals(dispatcher, result);
    }
}
