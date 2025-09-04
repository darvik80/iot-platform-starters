package xyz.crearts.iot.jsonrpc.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("JsonRpcWebSocketConfig Tests")
class JsonRpcWebSocketConfigTest {

    private final WebApplicationContextRunner contextRunner = new WebApplicationContextRunner()
            .withUserConfiguration(JsonRpcWebSocketConfig.class)
            .withBean("jsonRpcWebSocketHandler", JsonRpcWebSocketHandler.class,
                () -> new JsonRpcWebSocketHandler(new com.fasterxml.jackson.databind.ObjectMapper(),
                    new JsonRpcService(new xyz.crearts.iot.jsonrpc.rpc.JsonRpcDispatcher(), new com.fasterxml.jackson.databind.ObjectMapper())));

    @Test
    @DisplayName("Should create WebSocket config bean")
    void shouldCreateWebSocketConfigBean() {
        contextRunner.run(context -> {
            assertTrue(context.getBean(JsonRpcWebSocketConfig.class) instanceof WebSocketConfigurer);
        });
    }

    @Test
    @DisplayName("Should create WebSocket config when enabled")
    void shouldCreateWebSocketConfigWhenEnabled() {
        contextRunner
                .withPropertyValues("jsonrpc.websocket.enabled=true")
                .run(context -> {
                    assertEquals(1, context.getBeansOfType(JsonRpcWebSocketConfig.class).size());
                });
    }

    @Test
    @DisplayName("Should not create WebSocket config when disabled")
    void shouldNotCreateWebSocketConfigWhenDisabled() {
        contextRunner
                .withPropertyValues("jsonrpc.websocket.enabled=false")
                .run(context -> {
                    assertEquals(0, context.getBeansOfType(JsonRpcWebSocketConfig.class).size());
                });
    }

    @Test
    @DisplayName("Should create WebSocket config by default")
    void shouldCreateWebSocketConfigByDefault() {
        contextRunner.run(context -> {
            assertEquals(1, context.getBeansOfType(JsonRpcWebSocketConfig.class).size());
        });
    }
}