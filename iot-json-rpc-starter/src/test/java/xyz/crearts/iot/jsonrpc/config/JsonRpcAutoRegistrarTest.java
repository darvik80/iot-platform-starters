package xyz.crearts.iot.jsonrpc.config;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import xyz.crearts.iot.jsonrpc.annotations.JsonRpcMethod;
import xyz.crearts.iot.jsonrpc.rpc.JsonRpcDispatcher;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("JsonRpcAutoRegistrar Tests")
class JsonRpcAutoRegistrarTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withBean(ObjectMapper.class, ObjectMapper::new)
            .withBean(JsonRpcDispatcher.class, JsonRpcDispatcher::new)
            .withBean(JsonRpcAutoRegistrar.class, JsonRpcAutoRegistrar::new)
            .withBean(TestService.class, TestService::new);

    @Test
    @DisplayName("Should register annotated methods")
    void shouldRegisterAnnotatedMethods() {
        contextRunner.run(context -> {
            JsonRpcAutoRegistrar registrar = context.getBean(JsonRpcAutoRegistrar.class);
            // Ручная регистрация методов для тестирования
            registrar.registerAnnotatedMethods();

            JsonRpcDispatcher dispatcher = context.getBean(JsonRpcDispatcher.class);
            assertTrue(dispatcher.has("TestService.testMethod"));
            assertTrue(dispatcher.has("custom.method.name"));
        });
    }

    @Test
    @DisplayName("Should handle method without parameters")
    void shouldHandleMethodWithoutParameters() throws Exception {
        contextRunner.run(context -> {
            JsonRpcAutoRegistrar registrar = context.getBean(JsonRpcAutoRegistrar.class);
            // Ручная регистрация методов для тестирования
            registrar.registerAnnotatedMethods();

            JsonRpcDispatcher dispatcher = context.getBean(JsonRpcDispatcher.class);
            try {
                JsonNode result = dispatcher.get("TestService.testMethod").handle(null);
                assertNotNull(result);
                assertEquals("test response", result.asText());
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
    }

    @Test
    @DisplayName("Should handle method with custom name")
    void shouldHandleMethodWithCustomName() throws Exception {
        contextRunner.run(context -> {
            JsonRpcAutoRegistrar registrar = context.getBean(JsonRpcAutoRegistrar.class);
            // Ручная регистрация методов для тестирования
            registrar.registerAnnotatedMethods();

            JsonRpcDispatcher dispatcher = context.getBean(JsonRpcDispatcher.class);
            try {
                JsonNode result = dispatcher.get("custom.method.name").handle(null);
                assertNotNull(result);
                assertEquals("custom name response", result.asText());
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
    }

    static class TestService {
        @JsonRpcMethod
        public String testMethod() {
            return "test response";
        }

        @JsonRpcMethod("custom.method.name")
        public String methodWithCustomName() {
            return "custom name response";
        }
    }
}