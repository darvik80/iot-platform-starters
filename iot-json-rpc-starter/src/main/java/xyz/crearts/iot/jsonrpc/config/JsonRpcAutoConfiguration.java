package xyz.crearts.iot.jsonrpc.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.NullNode;
import com.fasterxml.jackson.databind.node.TextNode;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.web.socket.WebSocketHandler;
import xyz.crearts.iot.jsonrpc.rpc.JsonRpcDispatcher;

/**
 * Автоконфигурация для JSON-RPC Spring Boot Starter
 * 
 * <p>Эта конфигурация автоматически настраивает все необходимые компоненты
 * для работы JSON-RPC протокола через WebSocket и HTTP транспорты.</p>
 * 
 * <h3>Автоматически настраиваемые компоненты:</h3>
 * <ul>
 *   <li>JsonRpcDispatcher - диспетчер для маршрутизации запросов</li>
 *   <li>JsonRpcService - основной сервис обработки запросов</li>
 *   <li>JsonRpcHttpController - HTTP контроллер (при включении HTTP)</li>
 *   <li>JsonRpcWebSocketHandler - WebSocket обработчик (при включении WebSocket)</li>
 *   <li>JsonRpcAutoRegistrar - автоматическая регистрация аннотированных методов</li>
 * </ul>
 * 
 * <h3>Конфигурация через properties:</h3>
 * <pre>{@code
 * # WebSocket поддержка
 * jsonrpc.websocket.enabled=true
 * jsonrpc.websocket.endpoint=/jsonrpc
 * 
 * # HTTP поддержка
 * jsonrpc.http.enabled=true
 * jsonrpc.http.endpoint=/api/jsonrpc
 * jsonrpc.http.max-batch-size=50
 * }</pre>
 */
@AutoConfiguration
@ConditionalOnClass(WebSocketHandler.class)
@ConditionalOnWebApplication
@Import({
    JsonRpcWebSocketConfig.class,
    JsonRpcHttpController.class
})
public class JsonRpcAutoConfiguration {

    /**
     * Создает ObjectMapper для сериализации JSON
     * Используется только если не определен пользовательский bean
     * 
     * @return Jackson ObjectMapper с настройками по умолчанию
     */
    @Bean
    @ConditionalOnMissingBean
    public ObjectMapper objectMapper() {
        return new ObjectMapper();
    }

    /**
     * Создает диспетчер JSON-RPC запросов
     * 
     * <p>Диспетчер содержит встроенные демо методы:</p>
     * <ul>
     *   <li>ping -> возвращает "pong"</li>
     *   <li>echo -> возвращает переданные параметры</li>
     * </ul>
     * 
     * @return JsonRpcDispatcher с зарегистрированными демо методами
     */
    @Bean
    @ConditionalOnMissingBean
    public JsonRpcDispatcher jsonRpcDispatcher() {
        var jsonRpcDispatcher = new JsonRpcDispatcher();

        // Встроенные демо методы для тестирования

        // ping -> "pong" - простой метод для проверки связи
        jsonRpcDispatcher.register("ping", params -> new TextNode("pong"));

        // echo -> возвращает params как есть - для тестирования параметров
        jsonRpcDispatcher.register("echo", params -> params == null ? NullNode.getInstance() : params);

        return jsonRpcDispatcher;
    }

    /**
     * Создает основной сервис для обработки JSON-RPC запросов
     * 
     * <p>Этот сервис используется как HTTP контроллером, так и WebSocket обработчиком
     * для единообразной обработки JSON-RPC запросов.</p>
     * 
     * @param dispatcher диспетчер для маршрутизации запросов
     * @param objectMapper Jackson ObjectMapper для работы с JSON
     * @return JsonRpcService для обработки запросов
     */
    @Bean
    @ConditionalOnMissingBean
    public JsonRpcService jsonRpcService(JsonRpcDispatcher dispatcher, ObjectMapper objectMapper) {
        return new JsonRpcService(dispatcher, objectMapper);
    }

    /**
     * Создает WebSocket обработчик для JSON-RPC
     * 
     * <p>WebSocket обработчик использует JsonRpcService для единообразной
     * обработки запросов как через WebSocket, так и через HTTP.</p>
     * 
     * @param objectMapper Jackson ObjectMapper для работы с JSON
     * @param jsonRpcService сервис для обработки JSON-RPC запросов
     * @return JsonRpcWebSocketHandler для обработки WebSocket соединений
     */
    @Bean
    @ConditionalOnMissingBean
    public JsonRpcWebSocketHandler jsonRpcWebSocketHandler(ObjectMapper objectMapper, JsonRpcService jsonRpcService) {
        return new JsonRpcWebSocketHandler(objectMapper, jsonRpcService);
    }

    /**
     * Создает автоматический регистратор методов с аннотацией @JsonRpcMethod
     * 
     * <p>Этот компонент автоматически сканирует Spring бины и регистрирует
     * методы, помеченные аннотацией @JsonRpcMethod, в диспетчере.</p>
     * 
     * @return JsonRpcAutoRegistrar для автоматической регистрации методов
     */
    @Bean
    @ConditionalOnMissingBean
    public JsonRpcAutoRegistrar jsonRpcAutoRegistrar() {
        return new JsonRpcAutoRegistrar();
    }
}
