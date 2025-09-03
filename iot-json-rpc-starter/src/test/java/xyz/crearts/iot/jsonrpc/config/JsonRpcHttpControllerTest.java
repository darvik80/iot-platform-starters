package xyz.crearts.iot.jsonrpc.config;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.databind.node.TextNode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("JsonRpcHttpController Tests")
class JsonRpcHttpControllerTest {

    @Mock
    private JsonRpcService jsonRpcService;

    private ObjectMapper objectMapper;
    private JsonRpcHttpController controller;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        controller = new JsonRpcHttpController(jsonRpcService, objectMapper);
        ReflectionTestUtils.setField(controller, "maxBatchSize", 50);
    }

    @Test
    @DisplayName("Should handle valid single request")
    void shouldHandleValidSingleRequest() throws Exception {
        // Given
        ObjectNode expectedResponse = objectMapper.createObjectNode();
        expectedResponse.put("jsonrpc", "2.0");
        expectedResponse.set("result", new TextNode("success"));
        expectedResponse.put("id", 1);

        when(jsonRpcService.processRequest(any(ObjectNode.class))).thenReturn(expectedResponse);

        String requestJson = """
            {
                "jsonrpc": "2.0",
                "method": "test.method",
                "params": {"param": "value"},
                "id": 1
            }
            """;

        // When
        ResponseEntity<JsonNode> response = controller.handleJsonRpcRequest(requestJson);

        // Then
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("2.0", response.getBody().get("jsonrpc").asText());
        assertEquals("success", response.getBody().get("result").asText());
        assertEquals(1, response.getBody().get("id").asInt());

        verify(jsonRpcService).processRequest(any(ObjectNode.class));
    }

    @Test
    @DisplayName("Should handle notification and return 204")
    void shouldHandleNotificationAndReturn204() throws Exception {
        // Given
        when(jsonRpcService.processRequest(any(ObjectNode.class))).thenReturn(null);

        String requestJson = """
            {
                "jsonrpc": "2.0",
                "method": "test.notification",
                "params": {"param": "value"}
            }
            """;

        // When
        ResponseEntity<JsonNode> response = controller.handleJsonRpcRequest(requestJson);

        // Then
        assertEquals(HttpStatus.NO_CONTENT, response.getStatusCode());
        assertNull(response.getBody());

        verify(jsonRpcService).processRequest(any(ObjectNode.class));
    }

    @Test
    @DisplayName("Should handle valid batch request")
    void shouldHandleValidBatchRequest() throws Exception {
        // Given
        ObjectNode response1 = objectMapper.createObjectNode();
        response1.put("jsonrpc", "2.0");
        response1.set("result", new TextNode("result1"));
        response1.put("id", 1);

        ObjectNode response2 = objectMapper.createObjectNode();
        response2.put("jsonrpc", "2.0");
        response2.set("result", new TextNode("result2"));
        response2.put("id", 2);

        when(jsonRpcService.processRequest(any(ObjectNode.class)))
                .thenReturn(response1)
                .thenReturn(response2);

        String requestJson = """
            [
                {
                    "jsonrpc": "2.0",
                    "method": "test.method1",
                    "id": 1
                },
                {
                    "jsonrpc": "2.0",
                    "method": "test.method2",
                    "id": 2
                }
            ]
            """;

        // When
        ResponseEntity<JsonNode> response = controller.handleJsonRpcRequest(requestJson);

        // Then
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertTrue(response.getBody().isArray());
        assertEquals(2, response.getBody().size());

        ArrayNode responseArray = (ArrayNode) response.getBody();
        assertEquals("result1", responseArray.get(0).get("result").asText());
        assertEquals("result2", responseArray.get(1).get("result").asText());

        verify(jsonRpcService, times(2)).processRequest(any(ObjectNode.class));
    }

    @Test
    @DisplayName("Should handle batch with notifications and return 204 when all are notifications")
    void shouldHandleBatchWithNotificationsAndReturn204WhenAllAreNotifications() throws Exception {
        // Given
        when(jsonRpcService.processRequest(any(ObjectNode.class))).thenReturn(null);

        String requestJson = """
            [
                {
                    "jsonrpc": "2.0",
                    "method": "test.notification1"
                },
                {
                    "jsonrpc": "2.0",
                    "method": "test.notification2"
                }
            ]
            """;

        // When
        ResponseEntity<JsonNode> response = controller.handleJsonRpcRequest(requestJson);

        // Then
        assertEquals(HttpStatus.NO_CONTENT, response.getStatusCode());
        assertNull(response.getBody());

        verify(jsonRpcService, times(2)).processRequest(any(ObjectNode.class));
    }

    @Test
    @DisplayName("Should handle mixed batch with notifications and regular requests")
    void shouldHandleMixedBatchWithNotificationsAndRegularRequests() throws Exception {
        // Given
        ObjectNode regularResponse = objectMapper.createObjectNode();
        regularResponse.put("jsonrpc", "2.0");
        regularResponse.set("result", new TextNode("success"));
        regularResponse.put("id", 1);

        when(jsonRpcService.processRequest(any(ObjectNode.class)))
                .thenReturn(regularResponse) // First request returns response
                .thenReturn(null); // Second request is notification

        String requestJson = """
            [
                {
                    "jsonrpc": "2.0",
                    "method": "test.method",
                    "id": 1
                },
                {
                    "jsonrpc": "2.0",
                    "method": "test.notification"
                }
            ]
            """;

        // When
        ResponseEntity<JsonNode> response = controller.handleJsonRpcRequest(requestJson);

        // Then
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertTrue(response.getBody().isArray());
        assertEquals(1, response.getBody().size()); // Only one response for non-notification

        ArrayNode responseArray = (ArrayNode) response.getBody();
        assertEquals("success", responseArray.get(0).get("result").asText());

        verify(jsonRpcService, times(2)).processRequest(any(ObjectNode.class));
    }

    @Test
    @DisplayName("Should return error for empty batch")
    void shouldReturnErrorForEmptyBatch() throws Exception {
        // Given
        String requestJson = "[]";

        // When
        ResponseEntity<JsonNode> response = controller.handleJsonRpcRequest(requestJson);

        // Then
        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(-32600, response.getBody().get("error").get("code").asInt());
        assertEquals("Invalid Request", response.getBody().get("error").get("message").asText());
    }

    @Test
    @DisplayName("Should return error for batch exceeding max size")
    void shouldReturnErrorForBatchExceedingMaxSize() throws Exception {
        // Given
        ReflectionTestUtils.setField(controller, "maxBatchSize", 1);

        String requestJson = """
            [
                {"jsonrpc": "2.0", "method": "test1", "id": 1},
                {"jsonrpc": "2.0", "method": "test2", "id": 2}
            ]
            """;

        // When
        ResponseEntity<JsonNode> response = controller.handleJsonRpcRequest(requestJson);

        // Then
        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(-32600, response.getBody().get("error").get("code").asInt());
        assertTrue(response.getBody().get("error").get("message").asText().contains("exceeds maximum"));
    }

    @Test
    @DisplayName("Should handle invalid JSON")
    void shouldHandleInvalidJson() throws Exception {
        // Given
        String invalidJson = "{ invalid json }";

        // When
        ResponseEntity<JsonNode> response = controller.handleJsonRpcRequest(invalidJson);

        // Then
        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(-32700, response.getBody().get("error").get("code").asInt());
        assertEquals("Parse error", response.getBody().get("error").get("message").asText());
    }

    @Test
    @DisplayName("Should handle null JSON")
    void shouldHandleNullJson() throws Exception {
        // Given
        String nullJson = "null";

        // When
        ResponseEntity<JsonNode> response = controller.handleJsonRpcRequest(nullJson);

        // Then
        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(-32600, response.getBody().get("error").get("code").asInt());
        assertEquals("Invalid Request", response.getBody().get("error").get("message").asText());
    }

    @Test
    @DisplayName("Should handle primitive JSON values")
    void shouldHandlePrimitiveJsonValues() throws Exception {
        // Given
        String primitiveJson = "\"just a string\"";

        // When
        ResponseEntity<JsonNode> response = controller.handleJsonRpcRequest(primitiveJson);

        // Then
        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(-32600, response.getBody().get("error").get("code").asInt());
        assertEquals("Invalid Request", response.getBody().get("error").get("message").asText());
    }

    @Test
    @DisplayName("Should handle batch with invalid elements")
    void shouldHandleBatchWithInvalidElements() throws Exception {
        // Given
        ObjectNode validResponse = objectMapper.createObjectNode();
        validResponse.put("jsonrpc", "2.0");
        validResponse.set("result", new TextNode("success"));
        validResponse.put("id", 1);

        when(jsonRpcService.processRequest(any(ObjectNode.class))).thenReturn(validResponse);

        String requestJson = """
            [
                {
                    "jsonrpc": "2.0",
                    "method": "test.method",
                    "id": 1
                },
                "invalid element",
                {
                    "jsonrpc": "2.0",
                    "method": "test.method2",
                    "id": 2
                }
            ]
            """;

        // When
        ResponseEntity<JsonNode> response = controller.handleJsonRpcRequest(requestJson);

        // Then
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertTrue(response.getBody().isArray());
        assertEquals(3, response.getBody().size()); // Two valid responses + one error

        ArrayNode responseArray = (ArrayNode) response.getBody();

        // First response should be successful
        assertEquals("success", responseArray.get(0).get("result").asText());

        // Second response should be an error for invalid element
        assertEquals(-32600, responseArray.get(1).get("error").get("code").asInt());

        // Third response should be successful
        assertEquals("success", responseArray.get(2).get("result").asText());

        verify(jsonRpcService, times(2)).processRequest(any(ObjectNode.class));
    }

    @Test
    @DisplayName("Should handle OPTIONS request for CORS")
    void shouldHandleOptionsRequestForCors() {
        // When
        ResponseEntity<Void> response = controller.handleOptions();

        // Then
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals("*", response.getHeaders().getFirst("Access-Control-Allow-Origin"));
        assertEquals("POST, OPTIONS", response.getHeaders().getFirst("Access-Control-Allow-Methods"));
        assertEquals("Content-Type", response.getHeaders().getFirst("Access-Control-Allow-Headers"));
    }

    @Test
    @DisplayName("Should handle runtime exception during processing")
    void shouldHandleRuntimeExceptionDuringProcessing() throws Exception {
        // Given
        when(jsonRpcService.processRequest(any(ObjectNode.class)))
                .thenThrow(new RuntimeException("Unexpected error"));

        String requestJson = """
            {
                "jsonrpc": "2.0",
                "method": "test.method",
                "id": 1
            }
            """;

        // When
        ResponseEntity<JsonNode> response = controller.handleJsonRpcRequest(requestJson);

        // Then
        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(-32700, response.getBody().get("error").get("code").asInt());
        assertEquals("Parse error", response.getBody().get("error").get("message").asText());
    }
}
