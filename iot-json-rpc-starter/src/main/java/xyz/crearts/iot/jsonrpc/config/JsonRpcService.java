package xyz.crearts.iot.jsonrpc.config;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import xyz.crearts.iot.jsonrpc.rpc.JsonRpcDispatcher;
import xyz.crearts.iot.jsonrpc.rpc.JsonRpcHandler;

/**
 * Сервис для обработки JSON-RPC запросов
 * 
 * <p>Этот сервис содержит основную логику обработки JSON-RPC запросов,
 * которая может использоваться как HTTP контроллером, так и WebSocket обработчиком.
 * Реализует спецификацию JSON-RPC 2.0.</p>
 * 
 * <h3>Основные возможности:</h3>
 * <ul>
 *   <li>Валидация JSON-RPC запросов</li>
 *   <li>Диспетчеризация запросов к соответствующим обработчикам</li>
 *   <li>Обработка ошибок и исключений</li>
 *   <li>Поддержка уведомлений (notifications)</li>
 *   <li>Формирование ответов в соответствии со спецификацией</li>
 * </ul>
 * 
 * <h3>Обработка ошибок:</h3>
 * <p>Сервис автоматически обрабатывает следующие типы ошибок:</p>
 * <ul>
 *   <li>-32700: Parse error - ошибка парсинга JSON</li>
 *   <li>-32600: Invalid Request - некорректная структура запроса</li>
 *   <li>-32601: Method not found - метод не найден</li>
 *   <li>-32602: Invalid params - некорректные параметры</li>
 *   <li>-32603: Internal error - внутренняя ошибка</li>
 * </ul>
 * 
 * <h3>Формат запроса:</h3>
 * <pre>{@code
 * {
 *   "jsonrpc": "2.0",
 *   "method": "methodName",
 *   "params": { ... },  // опционально
 *   "id": 1             // опционально (без id = notification)
 * }
 * }</pre>
 * 
 * <h3>Формат ответа:</h3>
 * <pre>{@code
 * {
 *   "jsonrpc": "2.0",
 *   "result": { ... },  // или "error": { "code": ..., "message": ... }
 *   "id": 1
 * }
 * }</pre>
 * 
 * @author IoT Development Team
 * @version 1.0
 * @since 1.0
 * @see JsonRpcDispatcher
 * @see JsonRpcHandler
 */
@Service
public class JsonRpcService {

    private static final Logger logger = LoggerFactory.getLogger(JsonRpcService.class);

    private final JsonRpcDispatcher dispatcher;
    private final ObjectMapper objectMapper;

    /**
     * Конструктор сервиса
     * 
     * @param dispatcher диспетчер для маршрутизации запросов к обработчикам
     * @param objectMapper Jackson ObjectMapper для работы с JSON
     */
    @Autowired
    public JsonRpcService(JsonRpcDispatcher dispatcher, ObjectMapper objectMapper) {
        this.dispatcher = dispatcher;
        this.objectMapper = objectMapper;
    }

    /**
     * Обрабатывает единичный JSON-RPC запрос
     * 
     * <p>Метод выполняет полную валидацию запроса, диспетчеризацию к соответствующему
     * обработчику и формирование ответа. Поддерживает как обычные запросы с ответом,
     * так и уведомления без ответа.</p>
     * 
     * <h4>Валидация запроса:</h4>
     * <ul>
     *   <li>Проверка наличия поля "jsonrpc" со значением "2.0"</li>
     *   <li>Проверка наличия поля "method"</li>
     *   <li>Валидация типов полей</li>
     * </ul>
     * 
     * <h4>Обработка результата:</h4>
     * <ul>
     *   <li>Успешное выполнение: возвращает результат в поле "result"</li>
     *   <li>Ошибка выполнения: возвращает ошибку в поле "error"</li>
     *   <li>Уведомление: возвращает null (нет ответа)</li>
     * </ul>
     * 
     * @param request JSON объект с запросом
     * @return ObjectNode с ответом или null для уведомлений
     */
    public JsonNode processRequest(ObjectNode request) {
        JsonNode id = request.get("id");
        boolean isNotification = id == null;

        try {
            // Валидация основной структуры запроса
            if (!isValidRequest(request)) {
                if (isNotification) {
                    logger.warn("Invalid notification received, ignoring");
                    return null;
                }
                return createErrorResponse(id, -32600, "Invalid Request");
            }

            String method = request.get("method").asText();
            JsonNode params = request.get("params");

            logger.debug("Processing JSON-RPC request: method={}, id={}, isNotification={}", 
                        method, id, isNotification);

            // Ищем обработчик для метода
            JsonRpcHandler handler = dispatcher.get(method);
            if (handler == null) {
                logger.warn("Method not found: {}", method);
                if (isNotification) {
                    return null;
                }
                return createErrorResponse(id, -32601, "Method not found");
            }

            // Выполняем метод
            JsonNode result = handler.handle(params);

            // Для уведомлений не возвращаем ответ
            if (isNotification) {
                logger.debug("Processed notification successfully: method={}", method);
                return null;
            }

            // Создаем успешный ответ
            ObjectNode response = objectMapper.createObjectNode();
            response.put("jsonrpc", "2.0");
            response.set("result", result);
            response.set("id", id);

            logger.debug("JSON-RPC request processed successfully: method={}, id={}", method, id);
            return response;

        } catch (IllegalArgumentException e) {
            logger.warn("Invalid parameters for JSON-RPC method: {}", e.getMessage());
            if (isNotification) {
                return null;
            }
            return createErrorResponse(id, -32602, "Invalid params: " + e.getMessage());

        } catch (Exception e) {
            logger.error("Internal error processing JSON-RPC request", e);
            if (isNotification) {
                return null;
            }
            return createErrorResponse(id, -32603, "Internal error");
        }
    }

    /**
     * Проверяет валидность JSON-RPC запроса
     * 
     * <p>Валидирует структуру запроса в соответствии со спецификацией JSON-RPC 2.0:</p>
     * <ul>
     *   <li>Поле "jsonrpc" должно содержать "2.0"</li>
     *   <li>Поле "method" должно быть строкой</li>
     *   <li>Поле "params" опционально, но если присутствует, должно быть объектом или массивом</li>
     *   <li>Поле "id" опционально, может быть строкой, числом или null</li>
     * </ul>
     * 
     * @param request JSON объект для валидации
     * @return true если запрос валидный, false иначе
     */
    private boolean isValidRequest(ObjectNode request) {
        // Проверяем наличие и значение поля jsonrpc
        JsonNode jsonrpc = request.get("jsonrpc");
        if (jsonrpc == null || !jsonrpc.isTextual() || !"2.0".equals(jsonrpc.asText())) {
            return false;
        }

        // Проверяем наличие поля method
        JsonNode method = request.get("method");
        if (method == null || !method.isTextual()) {
            return false;
        }

        // Проверяем тип поля params (если присутствует)
        JsonNode params = request.get("params");
        if (params != null && !params.isObject() && !params.isArray()) {
            return false;
        }

        // Поле id может быть любого типа или отсутствовать
        return true;
    }

    /**
     * Создает JSON-RPC ответ с ошибкой
     * 
     * <p>Формирует стандартный ответ с ошибкой в соответствии со спецификацией JSON-RPC 2.0.
     * Ошибка содержит код и сообщение, а также идентификатор исходного запроса.</p>
     * 
     * <h4>Стандартные коды ошибок:</h4>
     * <ul>
     *   <li>-32700: Parse error</li>
     *   <li>-32600: Invalid Request</li>
     *   <li>-32601: Method not found</li>
     *   <li>-32602: Invalid params</li>
     *   <li>-32603: Internal error</li>
     *   <li>-32000 to -32099: Server error (зарезервированы для конкретных реализаций)</li>
     * </ul>
     * 
     * @param id идентификатор запроса (может быть null)
     * @param code код ошибки JSON-RPC
     * @param message описание ошибки
     * @return ObjectNode с ошибкой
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
     * Возвращает диспетчер для регистрации дополнительных методов
     * 
     * @return JsonRpcDispatcher для регистрации обработчиков методов
     */
    public JsonRpcDispatcher getDispatcher() {
        return dispatcher;
    }
}
