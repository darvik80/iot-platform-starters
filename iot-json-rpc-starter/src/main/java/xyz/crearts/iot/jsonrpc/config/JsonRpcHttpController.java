package xyz.crearts.iot.jsonrpc.config;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import xyz.crearts.iot.jsonrpc.rpc.JsonRpcDispatcher;

/**
 * HTTP контроллер для обработки JSON-RPC запросов через HTTP POST
 * 
 * <p>Этот контроллер предоставляет HTTP интерфейс для JSON-RPC протокола,
 * дополняя существующую WebSocket поддержку. Поддерживает как единичные
 * запросы, так и batch запросы в соответствии с спецификацией JSON-RPC 2.0.</p>
 * 
 * <h3>Основные возможности:</h3>
 * <ul>
 *   <li>Обработка единичных JSON-RPC запросов</li>
 *   <li>Поддержка batch запросов (массив запросов)</li>
 *   <li>Полная совместимость со спецификацией JSON-RPC 2.0</li>
 *   <li>Обработка уведомлений (notifications) без ответа</li>
 *   <li>Автоматическая обработка ошибок</li>
 * </ul>
 * 
 * <h3>Конфигурация:</h3>
 * <pre>{@code
 * jsonrpc:
 *   http:
 *     enabled: true
 *     endpoint: /api/jsonrpc
 *     max-batch-size: 50
 * }</pre>
 * 
 * <h3>Примеры использования:</h3>
 * 
 * <h4>Единичный запрос:</h4>
 * <pre>{@code
 * POST /api/jsonrpc
 * Content-Type: application/json
 * 
 * {
 *   "jsonrpc": "2.0",
 *   "method": "device.getStatus",
 *   "params": {"deviceId": "sensor-001"},
 *   "id": 1
 * }
 * }</pre>
 * 
 * <h4>Batch запрос:</h4>
 * <pre>{@code
 * POST /api/jsonrpc
 * Content-Type: application/json
 * 
 * [
 *   {"jsonrpc": "2.0", "method": "device.getStatus", "params": {"deviceId": "sensor-001"}, "id": 1},
 *   {"jsonrpc": "2.0", "method": "device.getStatus", "params": {"deviceId": "sensor-002"}, "id": 2}
 * ]
 * }</pre>
 * 
 * <h4>Уведомление (без ответа):</h4>
 * <pre>{@code
 * POST /api/jsonrpc
 * Content-Type: application/json
 * 
 * {
 *   "jsonrpc": "2.0",
 *   "method": "device.logEvent",
 *   "params": {"event": "startup", "deviceId": "sensor-001"}
 * }
 * }</pre>
 * 
 * @author IoT Development Team
 * @version 1.0
 * @since 1.0
 * @see JsonRpcDispatcher
 * @see JsonRpcService
 */
@RestController
@ConditionalOnProperty(name = "jsonrpc.http.enabled", havingValue = "true", matchIfMissing = true)
public class JsonRpcHttpController {

    private static final Logger logger = LoggerFactory.getLogger(JsonRpcHttpController.class);

    private final JsonRpcService jsonRpcService;
    private final ObjectMapper objectMapper;

    /**
     * Максимальный размер batch запроса
     */
    @Value("${jsonrpc.http.max-batch-size:50}")
    private int maxBatchSize;

    /**
     * Конструктор контроллера
     * 
     * @param jsonRpcService сервис для обработки JSON-RPC логики
     * @param objectMapper Jackson ObjectMapper для JSON сериализации
     */
    @Autowired
    public JsonRpcHttpController(JsonRpcService jsonRpcService, ObjectMapper objectMapper) {
        this.jsonRpcService = jsonRpcService;
        this.objectMapper = objectMapper;
    }

    /**
     * Обрабатывает JSON-RPC запросы через HTTP POST
     * 
     * <p>Метод принимает как единичные запросы, так и batch запросы.
     * Автоматически определяет тип запроса и обрабатывает соответствующим образом.</p>
     * 
     * <h4>Поддерживаемые форматы:</h4>
     * <ul>
     *   <li>Единичный запрос: JSON объект с полями jsonrpc, method, params, id</li>
     *   <li>Batch запрос: JSON массив с объектами запросов</li>
     *   <li>Уведомление: JSON объект без поля id</li>
     * </ul>
     * 
     * <h4>Коды ответов:</h4>
     * <ul>
     *   <li>200 OK: Успешная обработка запроса</li>
     *   <li>204 No Content: Обработка уведомления (без ответа)</li>
     *   <li>400 Bad Request: Некорректный JSON или структура запроса</li>
     *   <li>413 Payload Too Large: Превышен максимальный размер batch</li>
     *   <li>500 Internal Server Error: Внутренняя ошибка сервера</li>
     * </ul>
     * 
     * @param requestBody JSON строка с запросом или массивом запросов
     * @return ResponseEntity с JSON-RPC ответом или массивом ответов
     */
    @PostMapping(
        value = "${jsonrpc.http.endpoint:/api/jsonrpc}",
        consumes = MediaType.APPLICATION_JSON_VALUE,
        produces = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<JsonNode> handleJsonRpcRequest(@RequestBody String requestBody) {
        try {
            logger.debug("Received JSON-RPC HTTP request: {}", requestBody);

            // Парсим JSON
            JsonNode requestNode = objectMapper.readTree(requestBody);

            if (requestNode == null) {
                return createErrorResponse(null, -32600, "Invalid Request");
            }

            // Определяем тип запроса: единичный или batch
            if (requestNode.isArray()) {
                return handleBatchRequest((ArrayNode) requestNode);
            } else if (requestNode.isObject()) {
                return handleSingleRequest((ObjectNode) requestNode);
            } else {
                return createErrorResponse(null, -32600, "Invalid Request");
            }

        } catch (Exception e) {
            logger.error("Error processing JSON-RPC HTTP request", e);
            return createErrorResponse(null, -32700, "Parse error");
        }
    }

    /**
     * Обрабатывает единичный JSON-RPC запрос
     * 
     * @param request JSON объект с запросом
     * @return ResponseEntity с ответом или уведомлением
     */
    private ResponseEntity<JsonNode> handleSingleRequest(ObjectNode request) {
        JsonNode response = jsonRpcService.processRequest(request);

        if (response == null) {
            // Это уведомление (notification) - не нужно возвращать ответ
            logger.debug("Processed notification, returning 204 No Content");
            return ResponseEntity.noContent().build();
        }

        logger.debug("Returning JSON-RPC response: {}", response);
        return ResponseEntity.ok(response);
    }

    /**
     * Обрабатывает batch запрос (массив запросов)
     * 
     * @param requests массив JSON-RPC запросов
     * @return ResponseEntity с массивом ответов
     */
    private ResponseEntity<JsonNode> handleBatchRequest(ArrayNode requests) {
        // Проверяем размер batch запроса
        if (requests.size() > maxBatchSize) {
            logger.warn("Batch request size {} exceeds maximum allowed size {}", 
                       requests.size(), maxBatchSize);
            return createErrorResponse(null, -32600, 
                "Batch request size exceeds maximum allowed: " + maxBatchSize);
        }

        // Проверяем, что массив не пустой
        if (requests.size() == 0) {
            return createErrorResponse(null, -32600, "Invalid Request");
        }

        ArrayNode responses = objectMapper.createArrayNode();

        // Обрабатываем каждый запрос в batch
        for (JsonNode requestNode : requests) {
            if (requestNode.isObject()) {
                JsonNode response = jsonRpcService.processRequest((ObjectNode) requestNode);
                if (response != null) {
                    responses.add(response);
                }
            } else {
                // Добавляем ошибку для некорректного элемента
                ObjectNode errorResponse = createErrorObject(null, -32600, "Invalid Request");
                responses.add(errorResponse);
            }
        }

        // Если все запросы были уведомлениями, возвращаем 204
        if (responses.size() == 0) {
            logger.debug("All requests in batch were notifications, returning 204 No Content");
            return ResponseEntity.noContent().build();
        }

        logger.debug("Returning batch JSON-RPC responses, count: {}", responses.size());
        return ResponseEntity.ok(responses);
    }

    /**
     * Создает HTTP ответ с ошибкой
     * 
     * @param id идентификатор запроса
     * @param code код ошибки JSON-RPC
     * @param message сообщение об ошибке
     * @return ResponseEntity с ошибкой
     */
    private ResponseEntity<JsonNode> createErrorResponse(JsonNode id, int code, String message) {
        ObjectNode errorResponse = createErrorObject(id, code, message);

        HttpStatus status = switch (code) {
            case -32700 -> HttpStatus.BAD_REQUEST; // Parse error
            case -32600 -> HttpStatus.BAD_REQUEST; // Invalid Request
            case -32601 -> HttpStatus.NOT_FOUND;   // Method not found
            case -32602 -> HttpStatus.BAD_REQUEST; // Invalid params
            default -> HttpStatus.INTERNAL_SERVER_ERROR; // Internal error
        };

        return ResponseEntity.status(status).body(errorResponse);
    }

    /**
     * Создает объект ошибки JSON-RPC
     * 
     * @param id идентификатор запроса
     * @param code код ошибки
     * @param message сообщение об ошибке
     * @return ObjectNode с ошибкой
     */
    private ObjectNode createErrorObject(JsonNode id, int code, String message) {
        ObjectNode errorResponse = objectMapper.createObjectNode();
        errorResponse.put("jsonrpc", "2.0");

        ObjectNode error = objectMapper.createObjectNode();
        error.put("code", code);
        error.put("message", message);
        errorResponse.set("error", error);

        errorResponse.set("id", id);

        return errorResponse;
    }

    /**
     * Обработчик для методов OPTIONS (CORS preflight)
     * 
     * @return ResponseEntity с заголовками CORS
     */
    @RequestMapping(
        value = "${jsonrpc.http.endpoint:/api/jsonrpc}",
        method = RequestMethod.OPTIONS
    )
    public ResponseEntity<Void> handleOptions() {
        return ResponseEntity
                .ok()
                .header("Access-Control-Allow-Origin", "*")
                .header("Access-Control-Allow-Methods", "POST, OPTIONS")
                .header("Access-Control-Allow-Headers", "Content-Type")
                .build();
    }
}
