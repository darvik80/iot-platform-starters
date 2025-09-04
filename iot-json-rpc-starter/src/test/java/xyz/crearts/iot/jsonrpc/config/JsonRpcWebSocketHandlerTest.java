package xyz.crearts.iot.jsonrpc.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@DisplayName("JsonRpcWebSocketHandler Tests")
class JsonRpcWebSocketHandlerTest {

    private JsonRpcWebSocketHandler webSocketHandler;
    private ObjectMapper objectMapper;
    private JsonRpcService jsonRpcService;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        jsonRpcService = mock(JsonRpcService.class);
        webSocketHandler = new JsonRpcWebSocketHandler(objectMapper, jsonRpcService);
    }

    @Test
    @DisplayName("Should handle text message with valid JSON-RPC request")
    void shouldHandleTextMessageWithValidJsonRpcRequest() throws Exception {
        // Given
        WebSocketSession session = mock(WebSocketSession.class);
        ObjectNode request = objectMapper.createObjectNode();
        request.put("jsonrpc", "2.0");
        request.put("method", "test.method");
        request.put("id", 1);

        ObjectNode response = objectMapper.createObjectNode();
        response.put("jsonrpc", "2.0");
        response.put("result", "success");
        response.put("id", 1);

        when(jsonRpcService.processRequest(request)).thenReturn(response);

        TextMessage message = new TextMessage(objectMapper.writeValueAsString(request));

        // When
        webSocketHandler.handleTextMessage(session, message);

        // Then
        verify(jsonRpcService).processRequest(request);
        verify(session).sendMessage(any(TextMessage.class));
    }

    @Test
    @DisplayName("Should handle notification without sending response")
    void shouldHandleNotificationWithoutSendingResponse() throws Exception {
        // Given
        WebSocketSession session = mock(WebSocketSession.class);
        ObjectNode request = objectMapper.createObjectNode();
        request.put("jsonrpc", "2.0");
        request.put("method", "test.notification");
        // No ID = notification

        when(jsonRpcService.processRequest(request)).thenReturn(null);

        TextMessage message = new TextMessage(objectMapper.writeValueAsString(request));

        // When
        webSocketHandler.handleTextMessage(session, message);

        // Then
        verify(jsonRpcService).processRequest(request);
        verify(session, never()).sendMessage(any(TextMessage.class));
    }

    @Test
    @DisplayName("Should handle invalid JSON")
    void shouldHandleInvalidJson() throws Exception {
        // Given
        WebSocketSession session = mock(WebSocketSession.class);
        TextMessage message = new TextMessage("{ invalid json }");

        // When
        webSocketHandler.handleTextMessage(session, message);

        // Then
        verify(session).sendMessage(any(TextMessage.class));
    }

    @Test
    @DisplayName("Should handle null JSON")
    void shouldHandleNullJson() throws Exception {
        // Given
        WebSocketSession session = mock(WebSocketSession.class);
        TextMessage message = new TextMessage("null");

        // When
        webSocketHandler.handleTextMessage(session, message);

        // Then
        verify(session).sendMessage(any(TextMessage.class));
    }

    @Test
    @DisplayName("Should handle connection established")
    void shouldHandleConnectionEstablished() throws Exception {
        // Given
        WebSocketSession session = mock(WebSocketSession.class);
        when(session.getId()).thenReturn("test-session-id");

        // When
        webSocketHandler.afterConnectionEstablished(session);

        // Then
        // Should not throw exception
        assertTrue(true);
    }

    @Test
    @DisplayName("Should handle connection closed")
    void shouldHandleConnectionClosed() throws Exception {
        // Given
        WebSocketSession session = mock(WebSocketSession.class);
        when(session.getId()).thenReturn("test-session-id");
        CloseStatus closeStatus = CloseStatus.NORMAL;

        // When
        webSocketHandler.afterConnectionClosed(session, closeStatus);

        // Then
        // Should not throw exception
        assertTrue(true);
    }
}