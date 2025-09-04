# IoT JSON-RPC Starter

Spring Boot starter that provides JSON-RPC 2.0 protocol support for IoT applications. This library simplifies the implementation of JSON-RPC endpoints in Spring-based IoT applications with both HTTP and WebSocket support.

## Table of Contents
- [Overview](#overview)
- [Features](#features)
- [Installation](#installation)
- [Usage](#usage)
  - [Basic Setup](#basic-setup)
  - [Creating JSON-RPC Methods](#creating-json-rpc-methods)
  - [Request and Response Format](#request-and-response-format)
  - [Error Handling](#error-handling)
- [Examples](#examples)
  - [Complete Service Example](#complete-service-example)
  - [HTTP Client Example](#http-client-example)
  - [WebSocket Client Example](#websocket-client-example)
  - [Complex Parameters Handling](#complex-parameters-handling)
  - [Notification Handling](#notification-handling)
- [Configuration](#configuration)
- [Advanced Usage](#advanced-usage)
- [API Reference](#api-reference)
- [License](#license)

## Overview

IoT JSON-RPC Starter provides a simple way to implement JSON-RPC 2.0 protocol in your Spring Boot IoT applications. JSON-RPC is a lightweight remote procedure call protocol that uses JSON for data encoding, making it ideal for IoT systems where bandwidth and processing power might be limited.

The starter automatically configures all necessary components for JSON-RPC communication through both HTTP and WebSocket transports, with annotation-based method registration and automatic parameter conversion.

## Features

- Full JSON-RPC 2.0 specification support
- Automatic method registration and dispatching
- WebSocket transport support
- HTTP endpoint support
- Annotation-based RPC method declaration
- Automatic parameter conversion
- Spring Boot auto-configuration
- Support for batch requests
- Notification support (requests without response)
- Built-in demo methods (ping, echo)
- Comprehensive error handling
- CORS support for WebSocket
- Configurable endpoints and settings

## Installation

Add the dependency to your Maven project:

```xml
<dependency>
    <groupId>xyz.crearts.iot</groupId>
    <artifactId>iot-json-rpc-starter</artifactId>
    <version>0.0.1-SNAPSHOT</version>
</dependency>
```

Or for Gradle:

```gradle
implementation 'xyz.crearts.iot:iot-json-rpc-starter:0.0.1-SNAPSHOT'
```

## Usage

### Basic Setup

The starter automatically configures all necessary components when added to your Spring Boot project. No additional configuration is required for basic usage.

To enable specific transports, you can configure them in your `application.yml`:

```yaml
jsonrpc:
  websocket:
    enabled: true
    endpoint: /ws-rpc
  http:
    enabled: true
    endpoint: /rpc
```

### Creating JSON-RPC Methods

Create JSON-RPC methods by annotating your Spring service methods with `@JsonRpcMethod`:

```java
@Service
public class DeviceService {
    
    @JsonRpcMethod("device.getStatus")
    public DeviceStatus getStatus(String deviceId) {
        // Implementation here
        return new DeviceStatus(deviceId, "online");
    }
    
    @JsonRpcMethod("device.control")
    public boolean controlDevice(DeviceControlRequest request) {
        // Implementation here
        return true;
    }
    
    // Method without parameters
    @JsonRpcMethod("system.ping")
    public String ping() {
        return "pong";
    }
}
```

The starter automatically registers all methods annotated with `@JsonRpcMethod` and makes them available through both HTTP and WebSocket transports.

### Request and Response Format

JSON-RPC 2.0 request format:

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

JSON-RPC 2.0 response format:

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

For notifications (requests without response), omit the `id` field:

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

### Error Handling

The starter automatically handles various types of errors:

- Parse errors (-32700)
- Invalid requests (-32600)
- Method not found (-32601)
- Invalid parameters (-32602)
- Internal errors (-32603)

Error response format:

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

## Examples

### Complete Service Example

```java
@Service
public class DeviceManagementService {
    
    @JsonRpcMethod("device.register")
    public DeviceRegistrationResponse registerDevice(DeviceRegistrationRequest request) {
        // Validate input
        if (request.getDeviceId() == null || request.getDeviceId().isEmpty()) {
            throw new IllegalArgumentException("Device ID is required");
        }
        
        // Business logic here
        Device device = new Device();
        device.setId(request.getDeviceId());
        device.setType(request.getDeviceType());
        device.setStatus("registered");
        
        // Save to database or other storage
        // deviceRepository.save(device);
        
        return new DeviceRegistrationResponse(device.getId(), "registered");
    }
    
    @JsonRpcMethod("device.getStatus")
    public DeviceStatus getStatus(String deviceId) {
        if (deviceId == null || deviceId.isEmpty()) {
            throw new IllegalArgumentException("Device ID is required");
        }
        
        // Retrieve device status
        // Device device = deviceRepository.findById(deviceId);
        // return new DeviceStatus(device.getId(), device.getStatus());
        
        return new DeviceStatus(deviceId, "online");
    }
    
    @JsonRpcMethod("device.list")
    public List<Device> listDevices() {
        // Return list of all devices
        // return deviceRepository.findAll();
        return Arrays.asList(
            new Device("sensor-001", "temperature"),
            new Device("sensor-002", "humidity")
        );
    }
}
```

### HTTP Client Example

```bash
# Single request
curl -X POST http://localhost:8080/rpc \
  -H "Content-Type: application/json" \
  -d '{
    "jsonrpc": "2.0",
    "method": "device.getStatus",
    "params": {"deviceId": "sensor-001"},
    "id": 1
  }'

# Batch request
curl -X POST http://localhost:8080/rpc \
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

# Notification (no response expected)
curl -X POST http://localhost:8080/rpc \
  -H "Content-Type: application/json" \
  -d '{
    "jsonrpc": "2.0",
    "method": "device.logEvent",
    "params": {"event": "startup", "deviceId": "sensor-001"}
  }'
```

### WebSocket Client Example

```javascript
// JavaScript WebSocket client
const ws = new WebSocket('ws://localhost:8080/ws-rpc');

ws.onopen = function() {
    console.log('Connected to JSON-RPC WebSocket server');
    
    // Send a request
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
    console.log('Received response:', response);
};

ws.onclose = function() {
    console.log('Disconnected from JSON-RPC WebSocket server');
};

ws.onerror = function(error) {
    console.error('WebSocket error:', error);
};
```

### Complex Parameters Handling

```java
@Service
public class DataService {
    
    @JsonRpcMethod("data.query")
    public QueryResult queryData(QueryRequest request) {
        // Handle complex parameters
        // The starter automatically converts JSON parameters to your object
        return new QueryResult(request.getQuery(), Collections.emptyList());
    }
    
    @JsonRpcMethod("data.upload")
    public UploadResult uploadData(List<DataPoint> dataPoints) {
        // Handle array parameters
        return new UploadResult(dataPoints.size(), "success");
    }
}

// Data classes
public class QueryRequest {
    private String query;
    private Map<String, Object> filters;
    private int limit;
    
    // Getters and setters
}

public class DataPoint {
    private String timestamp;
    private double value;
    private String unit;
    
    // Getters and setters
}
```

### Notification Handling

```java
@Service
public class NotificationService {
    
    private static final Logger logger = LoggerFactory.getLogger(NotificationService.class);
    
    @JsonRpcMethod("device.logEvent")
    public void logDeviceEvent(DeviceEvent event) {
        // This is a notification (no response)
        // Method return type is void
        logger.info("Device event: {} from device {}", event.getEvent(), event.getDeviceId());
        
        // Process event - save to database, send alerts, etc.
        // eventRepository.save(event);
    }
    
    @JsonRpcMethod("system.heartbeat")
    public void heartbeat(String deviceId) {
        // Another notification example
        logger.debug("Heartbeat received from device: {}", deviceId);
        
        // Update device last seen timestamp
        // deviceService.updateLastSeen(deviceId);
    }
}

public class DeviceEvent {
    private String deviceId;
    private String event;
    private long timestamp;
    private Map<String, Object> data;
    
    // Getters and setters
}
```

## Configuration

### Application Properties

Configure the starter using `application.yml`:

```yaml
jsonrpc:
  websocket:
    enabled: true                    # Enable/disable WebSocket support
    endpoint: /ws-rpc              # WebSocket endpoint
    allowed-origins: "*"            # CORS configuration
    buffer-size: 8192               # Message buffer size
    max-text-message-size: 65536    # Maximum text message size
  http:
    enabled: true                   # Enable/disable HTTP support
    endpoint: /rpc                  # HTTP endpoint
    max-batch-size: 50              # Maximum batch request size
```

### Custom Configuration

You can customize the behavior by providing your own beans:

```java
@Configuration
public class JsonRpcConfig {
    
    @Bean
    @Primary
    public ObjectMapper customObjectMapper() {
        ObjectMapper mapper = new ObjectMapper();
        // Custom configuration
        return mapper;
    }
    
    @Bean
    public JsonRpcDispatcher customJsonRpcDispatcher() {
        JsonRpcDispatcher dispatcher = new JsonRpcDispatcher();
        // Register custom handlers
        dispatcher.register("custom.method", params -> {
            // Custom handler implementation
            return new TextNode("custom response");
        });
        return dispatcher;
    }
}
```

## Advanced Usage

### Manual Method Registration

You can manually register methods in the dispatcher:

```java
@Component
public class CustomMethodRegistrar {
    
    @Autowired
    private JsonRpcDispatcher dispatcher;
    
    @PostConstruct
    public void registerCustomMethods() {
        dispatcher.register("custom.dynamicMethod", params -> {
            // Dynamic method implementation
            ObjectNode result = JsonNodeFactory.instance.objectNode();
            result.put("message", "Dynamic method executed");
            result.put("timestamp", System.currentTimeMillis());
            return result;
        });
    }
}
```

### Custom Error Handling

Implement custom error handling by extending the service:

```java
@Service
public class CustomJsonRpcService extends JsonRpcService {
    
    public CustomJsonRpcService(JsonRpcDispatcher dispatcher, ObjectMapper objectMapper) {
        super(dispatcher, objectMapper);
    }
    
    @Override
    public JsonNode processRequest(ObjectNode request) {
        // Add custom preprocessing
        log.info("Processing custom request: {}", request.get("method"));
        
        // Call parent implementation
        JsonNode response = super.processRequest(request);
        
        // Add custom postprocessing
        log.info("Request processed successfully");
        
        return response;
    }
}
```

### Security Integration

Add security to your JSON-RPC methods:

```java
@Service
public class SecureDeviceService {
    
    @Autowired
    private AuthenticationService authenticationService;
    
    @JsonRpcMethod("device.secureCommand")
    public SecureCommandResponse executeSecureCommand(SecureCommandRequest request) {
        // Validate authentication
        if (!authenticationService.isAuthenticated(request.getToken())) {
            throw new SecurityException("Unauthorized access");
        }
        
        // Execute command
        return new SecureCommandResponse("Command executed successfully");
    }
}
```

## API Reference

### Core Classes

- `JsonRpcMethod` - Annotation for marking methods as JSON-RPC endpoints
- `JsonRpcDispatcher` - Dispatcher for routing requests to handlers
- `JsonRpcService` - Main service for processing JSON-RPC requests
- `JsonRpcRequest` - JSON-RPC request model
- `JsonRpcResponse` - JSON-RPC response model
- `JsonRpcError` - JSON-RPC error model
- `JsonRpcHandler` - Functional interface for handling requests

### Configuration Classes

- `JsonRpcAutoConfiguration` - Auto-configuration for JSON-RPC components
- `JsonRpcWebSocketConfig` - WebSocket configuration
- `JsonRpcHttpController` - HTTP controller for JSON-RPC requests
- `JsonRpcWebSocketHandler` - WebSocket handler for JSON-RPC requests
- `JsonRpcAutoRegistrar` - Automatic registrar for annotated methods

### Built-in Methods

The starter provides built-in demo methods for testing:

- `ping` - Returns "pong"
- `echo` - Returns the parameters as received

## License

This project is licensed under the MIT License - see the [LICENSE](LICENSE) file for details.