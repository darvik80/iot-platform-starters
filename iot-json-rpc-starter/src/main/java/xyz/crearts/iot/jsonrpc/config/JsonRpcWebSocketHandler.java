package xyz.crearts.iot.jsonrpc.config;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import xyz.crearts.iot.jsonrpc.rpc.JsonRpcError;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * WebSocket обработчик для JSON-RPC соединений
 * 
 * <p>Этот обработчик управляет WebSocket соединениями и обрабатывает JSON-RPC запросы
 * в режиме реального времени, используя JsonRpcService для единообразной обработки
 * запросов как в WebSocket, так и в HTTP транспортах.</p>
 * 
 * <h3>Основные возможности:</h3>
 * <ul>
 *   <li>Обработка WebSocket соединений (подключение/отключение)</li>
 *   <li>Парсинг и валидация JSON-RPC сообщений</li>
 *   <li>Поддержка единичных запросов и batch запросов</li>
 *   <li>Обработка уведомлений без ответа</li>
 *   <li>Автоматическая обработка ошибок</li>
 *   <li>Использование JsonRpcService для единообразной логики</li>
 * </ul>
 */
@Slf4j
@RequiredArgsConstructor
public class JsonRpcWebSocketHandler extends TextWebSocketHandler {

    private final ObjectMapper objectMapper;
    private final JsonRpcService jsonRpcService;

    /**
     * Вызывается при установлении WebSocket соединения
     */
    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        log.info("WebSocket connection established: sessionId={}, remoteAddress={}", 
                session.getId(), session.getRemoteAddress());
    }

    /**
     * Вызывается при закрытии WebSocket соединения
     */
    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) throws Exception {
        log.info("WebSocket connection closed: sessionId={}, status={}, reason={}", 
                session.getId(), status.getCode(), status.getReason());
    }

    /**
     * Обрабатывает текстовые сообщения WebSocket
     */
    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        String payload = message.getPayload();
        log.debug("Received WebSocket message from sessionId={}: {}", session.getId(), payload);

        try {
            JsonNode node = objectMapper.readTree(payload);

            if (node == null) {
                log.warn("Received null JSON from sessionId={}", session.getId());
                sendErrorResponse(session, null, JsonRpcError.PARSE_ERROR, "Parse error");
                return;
            }

            if (node.isArray()) {
                handleBatchRequest(session, (ArrayNode) node);
            } else if (node.isObject()) {
                handleSingleRequest(session, (ObjectNode) node);
            } else {
                log.warn("Invalid request structure from sessionId={}: not an object or array", session.getId());
                sendErrorResponse(session, null, JsonRpcError.INVALID_REQUEST, "Invalid Request type");
            }

        } catch (JsonProcessingException e) {
            log.error("JSON parse error from sessionId={}: {}", session.getId(), e.getMessage());
            sendErrorResponse(session, null, JsonRpcError.PARSE_ERROR, "Parse error");
        } catch (Exception e) {
            log.error("Error processing WebSocket message from sessionId={}", session.getId(), e);
            sendErrorResponse(session, null, JsonRpcError.INTERNAL_ERROR, "Internal error");
        }
    }

    /**
     * Обрабатывает единичный JSON-RPC запрос через WebSocket
     */
    private void handleSingleRequest(WebSocketSession session, ObjectNode request) throws IOException {
        JsonNode response = jsonRpcService.processRequest(request);

        // Отправляем ответ только если это не уведомление
        if (response != null) {
            String responseJson = objectMapper.writeValueAsString(response);
            session.sendMessage(new TextMessage(responseJson));
            log.debug("Sent WebSocket response to sessionId={}: {}", session.getId(), responseJson);
        } else {
            log.debug("Processed notification for sessionId={}, no response sent", session.getId());
        }
    }

    /**
     * Обрабатывает batch запрос (массив JSON-RPC запросов) через WebSocket
     */
    private void handleBatchRequest(WebSocketSession session, ArrayNode requests) throws IOException {
        // Проверяем, что batch не пустой
        if (requests.size() == 0) {
            log.warn("Empty batch request from sessionId={}", session.getId());
            sendErrorResponse(session, null, JsonRpcError.INVALID_REQUEST, "Invalid Request");
            return;
        }

        List<JsonNode> responses = new ArrayList<>();

        // Обрабатываем каждый запрос в batch
        for (JsonNode requestNode : requests) {
            if (requestNode.isObject()) {
                JsonNode response = jsonRpcService.processRequest((ObjectNode) requestNode);
                if (response != null) {
                    responses.add(response);
                }
            } else {
                // Некорректный элемент в batch - создаем ошибку
                ObjectNode errorResponse = createErrorResponse(null, JsonRpcError.INVALID_REQUEST, "Invalid Request in batch");
                responses.add(errorResponse);
            }
        }

        // Отправляем ответы только если есть что отправлять
        if (!responses.isEmpty()) {
            String responseJson = objectMapper.writeValueAsString(responses);
            session.sendMessage(new TextMessage(responseJson));
            log.debug("Sent batch WebSocket responses to sessionId={}, count={}: {}", 
                    session.getId(), responses.size(), responseJson);
        } else {
            log.debug("All requests in batch were notifications for sessionId={}, no responses sent", session.getId());
        }
    }

    /**
     * Отправляет ответ с ошибкой через WebSocket
     */
    private void sendErrorResponse(WebSocketSession session, JsonNode id, int code, String message) throws IOException {
        ObjectNode errorResponse = createErrorResponse(id, code, message);
        String responseJson = objectMapper.writeValueAsString(errorResponse);
        session.sendMessage(new TextMessage(responseJson));
        log.debug("Sent error response to sessionId={}: {}", session.getId(), responseJson);
    }

    /**
     * Создает объект ошибки JSON-RPC
     */
    private ObjectNode createErrorResponse(JsonNode id, int code, String message) {
        ObjectNode response = objectMapper.createObjectNode();
        response.put("jsonrpc", "2.0");

        ObjectNode error = objectMapper.createObjectNode();
        error.put("code", code);
        error.put("message", message);
        response.set("error", error);

        response.set("id", id);

        return response;
    }

    /**
     * Обработчик ошибок WebSocket соединения
     */
    @Override
    public void handleTransportError(WebSocketSession session, Throwable exception) throws Exception {
        log.error("WebSocket transport error for sessionId={}", session.getId(), exception);
        super.handleTransportError(session, exception);
    }
}
