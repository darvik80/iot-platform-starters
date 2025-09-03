// Java
package xyz.crearts.iot.jsonrpc.config;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

/**
 * Конфигурация WebSocket для JSON-RPC соединений
 * 
 * <p>Этот класс настраивает WebSocket эндпоинты для обработки JSON-RPC запросов.
 * Позволяет клиентам устанавливать постоянные соединения для двусторонней связи
 * с сервером через протокол JSON-RPC.</p>
 * 
 * <h3>Основные возможности:</h3>
 * <ul>
 *   <li>Регистрация WebSocket обработчиков для JSON-RPC</li>
 *   <li>Настройка разрешенных источников (CORS)</li>
 *   <li>Условная активация через properties</li>
 *   <li>Поддержка множественных эндпоинтов</li>
 * </ul>
 * 
 * <h3>Конфигурация через application.yml:</h3>
 * <pre>{@code
 * jsonrpc:
 *   websocket:
 *     enabled: true                    # Включить/выключить WebSocket поддержку
 *     endpoint: /jsonrpc              # Основной эндпоинт
 *     allowed-origins:                # CORS настройки
 *       - http://localhost:3000
 *       - https://mydomain.com
 *     buffer-size: 8192               # Размер буфера сообщений
 *     max-text-message-size: 65536    # Максимальный размер текстового сообщения
 * }</pre>
 * 
 * <h3>Пример использования с JavaScript клиентом:</h3>
 * <pre>{@code
 * // Подключение к WebSocket
 * const ws = new WebSocket('ws://localhost:8080/jsonrpc');
 * 
 * // Отправка JSON-RPC запроса
 * const request = {
 *   jsonrpc: "2.0",
 *   method: "getDeviceStatus",
 *   params: { deviceId: "sensor-001" },
 *   id: 1
 * };
 * ws.send(JSON.stringify(request));
 * 
 * // Обработка ответа
 * ws.onmessage = (event) => {
 *   const response = JSON.parse(event.data);
 *   console.log('Response:', response);
 * };
 * }</pre>
 * 
 * <h3>Безопасность:</h3>
 * <p>В production окружении обязательно настройте:</p>
 * <ul>
 *   <li>Конкретные разрешенные источники вместо "*"</li>
 *   <li>SSL/TLS для wss:// соединений</li>
 *   <li>Аутентификацию и авторизацию</li>
 *   <li>Ограничения по размеру сообщений</li>
 * </ul>
 * 
 * @author IoT Development Team
 * @version 1.0
 * @since 1.0
 * @see JsonRpcWebSocketHandler
 */
@Configuration
@EnableWebSocket
@ConditionalOnProperty(name = "jsonrpc.websocket.enabled", havingValue = "true", matchIfMissing = true)
public class JsonRpcWebSocketConfig implements WebSocketConfigurer {

    /**
     * Обработчик WebSocket соединений для JSON-RPC
     */
    @Autowired
    private JsonRpcWebSocketHandler jsonRpcWebSocketHandler;

    /**
     * Основной эндпоинт для JSON-RPC WebSocket соединений
     * По умолчанию: /jsonrpc
     */
    @Value("${jsonrpc.websocket.endpoint:/jsonrpc}")
    private String jsonRpcEndpoint;

    /**
     * Разрешенные источники для CORS политики
     * По умолчанию: * (все источники - только для разработки!)
     */
    @Value("${jsonrpc.websocket.allowed-origins:*}")
    private String[] allowedOrigins;

    /**
     * Регистрирует WebSocket обработчики для JSON-RPC соединений
     * 
     * <p>Метод настраивает маршрутизацию WebSocket соединений и применяет
     * политику CORS для обеспечения безопасности.</p>
     * 
     * <h4>Настраиваемые эндпоинты:</h4>
     * <ul>
     *   <li><code>/jsonrpc</code> - основной эндпоинт для JSON-RPC</li>
     *   <li><code>/jsonrpc/v1</code> - версионированный эндпоинт (опционально)</li>
     *   <li><code>/api/ws</code> - альтернативный эндпоинт (опционально)</li>
     * </ul>
     * 
     * <h4>CORS конфигурация:</h4>
     * <p>Для production окружения рекомендуется указать конкретные домены:</p>
     * <pre>{@code
     * .setAllowedOrigins("https://myapp.com", "https://admin.myapp.com")
     * }</pre>
     * 
     * <h4>Дополнительные настройки:</h4>
     * <pre>{@code
     * registry.addHandler(handler, "/jsonrpc")
     *         .setAllowedOrigins("https://mydomain.com")
     *         .withSockJS()  // Включить SockJS fallback
     *         .setClientLibraryUrl("//cdn.sockjs.org/sockjs-1.0.0.min.js");
     * }</pre>
     * 
     * @param registry реестр для регистрации WebSocket обработчиков
     * @throws IllegalArgumentException если обработчик не найден
     */
    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        // Основной эндпоинт для JSON-RPC WebSocket соединений
        registry.addHandler(jsonRpcWebSocketHandler, jsonRpcEndpoint)
                .setAllowedOrigins(allowedOrigins); // ВАЖНО: в продакшене используйте конкретные домены!

        // Дополнительные эндпоинты для версионирования API
        // Раскомментируйте при необходимости:

        // Версионированный эндпоинт для обратной совместимости
        // registry.addHandler(jsonRpcWebSocketHandler, "/jsonrpc/v1")
        //         .setAllowedOrigins(allowedOrigins);

        // Альтернативный путь для REST-like архитектуры
        // registry.addHandler(jsonRpcWebSocketHandler, "/api/ws/jsonrpc")
        //         .setAllowedOrigins(allowedOrigins);

        // С поддержкой SockJS для браузеров без нативной поддержки WebSocket
        // registry.addHandler(jsonRpcWebSocketHandler, "/jsonrpc")
        //         .setAllowedOrigins(allowedOrigins)
        //         .withSockJS()
        //         .setClientLibraryUrl("//cdn.sockjs.org/sockjs-1.0.0.min.js");
    }
}