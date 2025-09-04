# IoT JSON-RPC Starter

Spring Boot starter, предоставляющий поддержку протокола JSON-RPC 2.0 для IoT-приложений. Эта библиотека упрощает реализацию конечных точек JSON-RPC в IoT-приложениях на основе Spring с поддержкой как HTTP, так и WebSocket.

## Содержание
- [Обзор](#обзор)
- [Возможности](#возможности)
- [Установка](#установка)
- [Использование](#использование)
  - [Базовая настройка](#базовая-настройка)
  - [Создание JSON-RPC методов](#создание-json-rpc-методов)
  - [Формат запроса и ответа](#формат-запроса-и-ответа)
  - [Обработка ошибок](#обработка-ошибок)
- [Примеры](#примеры)
  - [Полный пример сервиса](#полный-пример-сервиса)
  - [Пример HTTP клиента](#пример-http-клиента)
  - [Пример WebSocket клиента](#пример-websocket-клиента)
  - [Работа со сложными параметрами](#работа-со-сложными-параметрами)
  - [Обработка уведомлений](#обработка-уведомлений)
- [Конфигурация](#конфигурация)
- [Расширенное использование](#расширенное-использование)
- [Справочник API](#справочник-api)
- [Лицензия](#лицензия)

## Обзор

IoT JSON-RPC Starter предоставляет простой способ реализации протокола JSON-RPC 2.0 в ваших IoT-приложениях на Spring Boot. JSON-RPC - это легковесный протокол удаленного вызова процедур, который использует JSON для кодирования данных, что делает его идеальным для IoT-систем, где пропускная способность и вычислительная мощность могут быть ограничены.

Starter автоматически настраивает все необходимые компоненты для обмена сообщениями JSON-RPC через транспорты HTTP и WebSocket с регистрацией методов на основе аннотаций и автоматическим преобразованием параметров.

## Возможности

- Полная поддержка спецификации JSON-RPC 2.0
- Автоматическая регистрация и диспетчеризация методов
- Поддержка транспорта WebSocket
- Поддержка HTTP endpoint'ов
- Объявление RPC-методов на основе аннотаций
- Автоматическое преобразование параметров
- Автоконфигурация Spring Boot
- Поддержка пакетных запросов
- Поддержка уведомлений (запросы без ответа)
- Встроенные демо-методы (ping, echo)
- Комплексная обработка ошибок
- Поддержка CORS для WebSocket
- Настраиваемые конечные точки и параметры

## Установка

Добавьте зависимость в ваш Maven проект:

```xml
<dependency>
    <groupId>xyz.crearts.iot</groupId>
    <artifactId>iot-json-rpc-starter</artifactId>
    <version>0.0.1-SNAPSHOT</version>
</dependency>
```

Или для Gradle:

```gradle
implementation 'xyz.crearts.iot:iot-json-rpc-starter:0.0.1-SNAPSHOT'
```

## Использование

### Базовая настройка

Starter автоматически настраивает все необходимые компоненты при добавлении в ваш проект Spring Boot. Для базового использования дополнительная конфигурация не требуется.

Для включения определенных транспортов вы можете настроить их в вашем `application.yml`:

```yaml
jsonrpc:
  websocket:
    enabled: true
    endpoint: /jsonrpc
  http:
    enabled: true
    endpoint: /api/jsonrpc
```

### Создание JSON-RPC методов

Создайте JSON-RPC методы, аннотируя методы вашего Spring-сервиса с помощью `@JsonRpcMethod`:

```java
@Service
public class DeviceService {
    
    @JsonRpcMethod("device.getStatus")
    public DeviceStatus getStatus(String deviceId) {
        // Реализация здесь
        return new DeviceStatus(deviceId, "online");
    }
    
    @JsonRpcMethod("device.control")
    public boolean controlDevice(DeviceControlRequest request) {
        // Реализация здесь
        return true;
    }
    
    // Метод без параметров
    @JsonRpcMethod("system.ping")
    public String ping() {
        return "pong";
    }
}
```

Starter автоматически регистрирует все методы, аннотированные с помощью `@JsonRpcMethod`, и делает их доступными через транспорты HTTP и WebSocket.

### Формат запроса и ответа

Формат запроса JSON-RPC 2.0:

```json
{
  "jsonrpc": "2.0",
  "method": "device.getStatus",
  "params": {
    "deviceId": "sensor-001"
  },
  "id": 1
}
```

Формат ответа JSON-RPC 2.0:

```json
{
  "jsonrpc": "2.0",
  "result": {
    "deviceId": "sensor-001",
    "status": "online"
  },
  "id": 1
}
```

Для уведомлений (запросов без ответа) опустите поле `id`:

```json
{
  "jsonrpc": "2.0",
  "method": "device.logEvent",
  "params": {
    "event": "startup",
    "deviceId": "sensor-001"
  }
}
```

### Обработка ошибок

Starter автоматически обрабатывает различные типы ошибок:

- Ошибки парсинга (-32700)
- Некорректные запросы (-32600)
- Метод не найден (-32601)
- Некорректные параметры (-32602)
- Внутренние ошибки (-32603)

Формат ответа об ошибке:

```json
{
  "jsonrpc": "2.0",
  "error": {
    "code": -32601,
    "message": "Method not found"
  },
  "id": 1
}
```

## Примеры

### Полный пример сервиса

```java
@Service
public class DeviceManagementService {
    
    @JsonRpcMethod("device.register")
    public DeviceRegistrationResponse registerDevice(DeviceRegistrationRequest request) {
        // Проверка входных данных
        if (request.getDeviceId() == null || request.getDeviceId().isEmpty()) {
            throw new IllegalArgumentException("Device ID is required");
        }
        
        // Бизнес-логика здесь
        Device device = new Device();
        device.setId(request.getDeviceId());
        device.setType(request.getDeviceType());
        device.setStatus("registered");
        
        // Сохранение в базу данных или другое хранилище
        // deviceRepository.save(device);
        
        return new DeviceRegistrationResponse(device.getId(), "registered");
    }
    
    @JsonRpcMethod("device.getStatus")
    public DeviceStatus getStatus(String deviceId) {
        if (deviceId == null || deviceId.isEmpty()) {
            throw new IllegalArgumentException("Device ID is required");
        }
        
        // Получение статуса устройства
        // Device device = deviceRepository.findById(deviceId);
        // return new DeviceStatus(device.getId(), device.getStatus());
        
        return new DeviceStatus(deviceId, "online");
    }
    
    @JsonRpcMethod("device.list")
    public List<Device> listDevices() {
        // Возврат списка всех устройств
        // return deviceRepository.findAll();
        return Arrays.asList(
            new Device("sensor-001", "temperature"),
            new Device("sensor-002", "humidity")
        );
    }
}
```

### Пример HTTP клиента

```bash
# Единичный запрос
curl -X POST http://localhost:8080/api/jsonrpc \
  -H "Content-Type: application/json" \
  -d '{
    "jsonrpc": "2.0",
    "method": "device.getStatus",
    "params": {"deviceId": "sensor-001"},
    "id": 1
  }'

# Пакетный запрос
curl -X POST http://localhost:8080/api/jsonrpc \
  -H "Content-Type: application/json" \
  -d '[
    {
      "jsonrpc": "2.0",
      "method": "device.getStatus",
      "params": {"deviceId": "sensor-001"},
      "id": 1
    },
    {
      "jsonrpc": "2.0",
      "method": "device.getStatus",
      "params": {"deviceId": "sensor-002"},
      "id": 2
    }
  ]'

# Уведомление (ответ не ожидается)
curl -X POST http://localhost:8080/api/jsonrpc \
  -H "Content-Type: application/json" \
  -d '{
    "jsonrpc": "2.0",
    "method": "device.logEvent",
    "params": {"event": "startup", "deviceId": "sensor-001"}
  }'
```

### Пример WebSocket клиента

```javascript
// JavaScript WebSocket клиент
const ws = new WebSocket('ws://localhost:8080/jsonrpc');

ws.onopen = function() {
    console.log('Подключен к JSON-RPC WebSocket серверу');
    
    // Отправка запроса
    const request = {
        jsonrpc: "2.0",
        method: "device.getStatus",
        params: { deviceId: "sensor-001" },
        id: 1
    };
    
    ws.send(JSON.stringify(request));
};

ws.onmessage = function(event) {
    const response = JSON.parse(event.data);
    console.log('Получен ответ:', response);
};

ws.onclose = function() {
    console.log('Отключен от JSON-RPC WebSocket сервера');
};

ws.onerror = function(error) {
    console.error('Ошибка WebSocket:', error);
};
```

### Работа со сложными параметрами

```java
@Service
public class DataService {
    
    @JsonRpcMethod("data.query")
    public QueryResult queryData(QueryRequest request) {
        // Обработка сложных параметров
        // Starter автоматически преобразует JSON-параметры в ваш объект
        return new QueryResult(request.getQuery(), Collections.emptyList());
    }
    
    @JsonRpcMethod("data.upload")
    public UploadResult uploadData(List<DataPoint> dataPoints) {
        // Обработка массива параметров
        return new UploadResult(dataPoints.size(), "success");
    }
}

// Классы данных
public class QueryRequest {
    private String query;
    private Map<String, Object> filters;
    private int limit;
    
    // Геттеры и сеттеры
}

public class DataPoint {
    private String timestamp;
    private double value;
    private String unit;
    
    // Геттеры и сеттеры
}
```

### Обработка уведомлений

```java
@Service
public class NotificationService {
    
    private static final Logger logger = LoggerFactory.getLogger(NotificationService.class);
    
    @JsonRpcMethod("device.logEvent")
    public void logDeviceEvent(DeviceEvent event) {
        // Это уведомление (без ответа)
        // Тип возвращаемого значения метода - void
        logger.info("Событие устройства: {} от устройства {}", event.getEvent(), event.getDeviceId());
        
        // Обработка события - сохранение в базу данных, отправка уведомлений и т.д.
        // eventRepository.save(event);
    }
    
    @JsonRpcMethod("system.heartbeat")
    public void heartbeat(String deviceId) {
        // Еще один пример уведомления
        logger.debug("Получено сердцебиение от устройства: {}", deviceId);
        
        // Обновление времени последнего соединения устройства
        // deviceService.updateLastSeen(deviceId);
    }
}

public class DeviceEvent {
    private String deviceId;
    private String event;
    private long timestamp;
    private Map<String, Object> data;
    
    // Геттеры и сеттеры
}
```

## Конфигурация

### Свойства приложения

Настройте starter с помощью `application.yml`:

```yaml
jsonrpc:
  websocket:
    enabled: true                    # Включение/выключение поддержки WebSocket
    endpoint: /jsonrpc              # Конечная точка WebSocket
    allowed-origins: "*"            # Конфигурация CORS
    buffer-size: 8192               # Размер буфера сообщений
    max-text-message-size: 65536    # Максимальный размер текстового сообщения
  http:
    enabled: true                   # Включение/выключение поддержки HTTP
    endpoint: /api/jsonrpc          # Конечная точка HTTP
    max-batch-size: 50              # Максимальный размер пакетного запроса
```

### Пользовательская конфигурация

Вы можете настроить поведение, предоставив свои собственные бины:

```java
@Configuration
public class JsonRpcConfig {
    
    @Bean
    @Primary
    public ObjectMapper customObjectMapper() {
        ObjectMapper mapper = new ObjectMapper();
        // Пользовательская конфигурация
        return mapper;
    }
    
    @Bean
    public JsonRpcDispatcher customJsonRpcDispatcher() {
        JsonRpcDispatcher dispatcher = new JsonRpcDispatcher();
        // Регистрация пользовательских обработчиков
        dispatcher.register("custom.method", params -> {
            // Реализация пользовательского обработчика
            return new TextNode("custom response");
        });
        return dispatcher;
    }
}
```

## Расширенное использование

### Ручная регистрация методов

Вы можете вручную зарегистрировать методы в диспетчере:

```java
@Component
public class CustomMethodRegistrar {
    
    @Autowired
    private JsonRpcDispatcher dispatcher;
    
    @PostConstruct
    public void registerCustomMethods() {
        dispatcher.register("custom.dynamicMethod", params -> {
            // Реализация динамического метода
            ObjectNode result = JsonNodeFactory.instance.objectNode();
            result.put("message", "Dynamic method executed");
            result.put("timestamp", System.currentTimeMillis());
            return result;
        });
    }
}
```

### Пользовательская обработка ошибок

Реализуйте пользовательскую обработку ошибок, расширив сервис:

```java
@Service
public class CustomJsonRpcService extends JsonRpcService {
    
    public CustomJsonRpcService(JsonRpcDispatcher dispatcher, ObjectMapper objectMapper) {
        super(dispatcher, objectMapper);
    }
    
    @Override
    public JsonNode processRequest(ObjectNode request) {
        // Добавление пользовательской предварительной обработки
        log.info("Обработка пользовательского запроса: {}", request.get("method"));
        
        // Вызов родительской реализации
        JsonNode response = super.processRequest(request);
        
        // Добавление пользовательской постобработки
        log.info("Запрос успешно обработан");
        
        return response;
    }
}
```

### Интеграция безопасности

Добавьте безопасность к вашим JSON-RPC методам:

```java
@Service
public class SecureDeviceService {
    
    @Autowired
    private AuthenticationService authenticationService;
    
    @JsonRpcMethod("device.secureCommand")
    public SecureCommandResponse executeSecureCommand(SecureCommandRequest request) {
        // Проверка аутентификации
        if (!authenticationService.isAuthenticated(request.getToken())) {
            throw new SecurityException("Unauthorized access");
        }
        
        // Выполнение команды
        return new SecureCommandResponse("Command executed successfully");
    }
}
```

## Справочник API

### Основные классы

- `JsonRpcMethod` - Аннотация для пометки методов как конечных точек JSON-RPC
- `JsonRpcDispatcher` - Диспетчер для маршрутизации запросов к обработчикам
- `JsonRpcService` - Основной сервис для обработки запросов JSON-RPC
- `JsonRpcRequest` - Модель запроса JSON-RPC
- `JsonRpcResponse` - Модель ответа JSON-RPC
- `JsonRpcError` - Модель ошибки JSON-RPC
- `JsonRpcHandler` - Функциональный интерфейс для обработки запросов

### Классы конфигурации

- `JsonRpcAutoConfiguration` - Автоконфигурация для компонентов JSON-RPC
- `JsonRpcWebSocketConfig` - Конфигурация WebSocket
- `JsonRpcHttpController` - HTTP контроллер для запросов JSON-RPC
- `JsonRpcWebSocketHandler` - Обработчик WebSocket для запросов JSON-RPC
- `JsonRpcAutoRegistrar` - Автоматический регистратор для аннотированных методов

### Встроенные методы

Starter предоставляет встроенные демо-методы для тестирования:

- `ping` - Возвращает "pong"
- `echo` - Возвращает параметры как есть

## Лицензия

Этот проект лицензирован по лицензии MIT - смотрите файл [LICENSE](LICENSE) для получения подробной информации.