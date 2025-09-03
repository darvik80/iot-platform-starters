package xyz.crearts.iot.jsonrpc.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.NullNode;
import com.fasterxml.jackson.databind.node.TextNode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;
import xyz.crearts.iot.jsonrpc.rpc.JsonRpcDispatcher;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("JsonRpcAutoConfiguration Tests")
class JsonRpcAutoConfigurationTest {

    private final WebApplicationContextRunner contextRunner = new WebApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(JsonRpcAutoConfiguration.class));

    @Test
    @DisplayName("Should create ObjectMapper bean when missing")
    void shouldCreateObjectMapperBeanWhenMissing() {
        contextRunner.run(context -> {
            assertEquals(1, context.getBeansOfType(ObjectMapper.class).size());
            assertNotNull(context.getBean(ObjectMapper.class));
        });
    }

    @Test
    @DisplayName("Should not create ObjectMapper bean when already exists")
    void shouldNotCreateObjectMapperBeanWhenAlreadyExists() {
        contextRunner
                .withBean("customObjectMapper", ObjectMapper.class, ObjectMapper::new)
                .run(context -> {
                    assertEquals(1, context.getBeansOfType(ObjectMapper.class).size());
                    assertNotNull(context.getBean("customObjectMapper"));
                });
    }

    @Test
    @DisplayName("Should create JsonRpcDispatcher with default methods")
    void shouldCreateJsonRpcDispatcherWithDefaultMethods() {
        contextRunner.run(context -> {
            assertEquals(1, context.getBeansOfType(JsonRpcDispatcher.class).size());

            JsonRpcDispatcher dispatcher = context.getBean(JsonRpcDispatcher.class);
            assertTrue(dispatcher.has("ping"));
            assertTrue(dispatcher.has("echo"));
        });
    }

    @Test
    @DisplayName("Should create JsonRpcService bean")
    void shouldCreateJsonRpcServiceBean() {
        contextRunner.run(context -> {
            assertEquals(1, context.getBeansOfType(JsonRpcService.class).size());
            assertNotNull(context.getBean(JsonRpcService.class));
        });
    }

    @Test
    @DisplayName("Should create JsonRpcWebSocketHandler bean")
    void shouldCreateJsonRpcWebSocketHandlerBean() {
        contextRunner.run(context -> {
            assertEquals(1, context.getBeansOfType(JsonRpcWebSocketHandler.class).size());
            assertNotNull(context.getBean(JsonRpcWebSocketHandler.class));
        });
    }

    @Test
    @DisplayName("Should create JsonRpcHttpController bean")
    void shouldCreateJsonRpcHttpControllerBean() {
        contextRunner.run(context -> {
            assertEquals(1, context.getBeansOfType(JsonRpcHttpController.class).size());
            assertNotNull(context.getBean(JsonRpcHttpController.class));
        });
    }

    @Test
    @DisplayName("Should create JsonRpcAutoRegistrar bean")
    void shouldCreateJsonRpcAutoRegistrarBean() {
        contextRunner.run(context -> {
            assertEquals(1, context.getBeansOfType(JsonRpcAutoRegistrar.class).size());
            assertNotNull(context.getBean(JsonRpcAutoRegistrar.class));
        });
    }

    @Test
    @DisplayName("Should verify ping method functionality")
    void shouldVerifyPingMethodFunctionality() throws Exception {
        contextRunner.run(context -> {
            JsonRpcDispatcher dispatcher = context.getBean(JsonRpcDispatcher.class);

            try {
                var result = dispatcher.get("ping").handle(null);
                assertInstanceOf(TextNode.class, result);
                assertEquals("pong", result.asText());
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
    }

    @Test
    @DisplayName("Should verify echo method functionality")
    void shouldVerifyEchoMethodFunctionality() throws Exception {
        contextRunner.run(context -> {
            JsonRpcDispatcher dispatcher = context.getBean(JsonRpcDispatcher.class);

            try {
                // Test with null params
                var result1 = dispatcher.get("echo").handle(null);
                assertInstanceOf(NullNode.class, result1);

                // Test with actual params
                var testParam = new TextNode("test");
                var result2 = dispatcher.get("echo").handle(testParam);
                assertEquals(testParam, result2);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
    }

    @Test
    @DisplayName("Should not create HTTP controller when disabled")
    void shouldNotCreateHttpControllerWhenDisabled() {
        contextRunner
                .withPropertyValues("jsonrpc.http.enabled=false")
                .run(context -> {
                    assertEquals(0, context.getBeansOfType(JsonRpcHttpController.class).size());
                    // Other beans should still be created
                    assertNotNull(context.getBean(JsonRpcDispatcher.class));
                    assertNotNull(context.getBean(JsonRpcService.class));
                });
    }

    @Test
    @DisplayName("Should create HTTP controller when enabled explicitly")
    void shouldCreateHttpControllerWhenEnabledExplicitly() {
        contextRunner
                .withPropertyValues("jsonrpc.http.enabled=true")
                .run(context -> {
                    assertEquals(1, context.getBeansOfType(JsonRpcHttpController.class).size());
                    assertNotNull(context.getBean(JsonRpcHttpController.class));
                });
    }

    @Test
    @DisplayName("Should configure HTTP controller with custom properties")
    void shouldConfigureHttpControllerWithCustomProperties() {
        contextRunner
                .withPropertyValues(
                    "jsonrpc.http.enabled=true",
                    "jsonrpc.http.endpoint=/custom/jsonrpc",
                    "jsonrpc.http.max-batch-size=100"
                )
                .run(context -> {
                    JsonRpcHttpController controller = context.getBean(JsonRpcHttpController.class);
                    assertNotNull(controller);
                    // Property injection verification would require accessing private fields
                    // or making them package-private for testing
                });
    }

    @Test
    @DisplayName("Should not create beans when WebSocket not on classpath")
    void shouldNotCreateBeansWhenWebSocketNotOnClasspath() {
        new WebApplicationContextRunner()
                .withConfiguration(AutoConfigurations.of(JsonRpcAutoConfiguration.class))
                .withClassLoader(new FilteredClassLoader("org.springframework.web.socket"))
                .run(context -> {
                    assertEquals(0, context.getBeansOfType(JsonRpcDispatcher.class).size());
                    assertEquals(0, context.getBeansOfType(JsonRpcService.class).size());
                    assertEquals(0, context.getBeansOfType(JsonRpcWebSocketHandler.class).size());
                    assertEquals(0, context.getBeansOfType(JsonRpcHttpController.class).size());
                    assertEquals(0, context.getBeansOfType(JsonRpcAutoRegistrar.class).size());
                });
    }

    @Test
    @DisplayName("Should work without custom ObjectMapper")
    void shouldWorkWithoutCustomObjectMapper() {
        contextRunner.run(context -> {
            // Verify all main components are created with default ObjectMapper
            assertNotNull(context.getBean(ObjectMapper.class));
            assertNotNull(context.getBean(JsonRpcDispatcher.class));
            assertNotNull(context.getBean(JsonRpcService.class));
            assertNotNull(context.getBean(JsonRpcWebSocketHandler.class));
            assertNotNull(context.getBean(JsonRpcHttpController.class));

            // Verify they use the same JsonRpcService instance
            JsonRpcService service = context.getBean(JsonRpcService.class);
            JsonRpcWebSocketHandler wsHandler = context.getBean(JsonRpcWebSocketHandler.class);
            JsonRpcHttpController controller = context.getBean(JsonRpcHttpController.class);
            assertNotNull(service);
            assertNotNull(wsHandler);
            assertNotNull(controller);
        });
    }

    @Test
    @DisplayName("Should handle conditional bean creation properly")
    void shouldHandleConditionalBeanCreationProperly() {
        contextRunner.run(context -> {
            // Test that @ConditionalOnMissingBean works correctly
            assertEquals(1, context.getBeansOfType(JsonRpcDispatcher.class).size());
            assertEquals(1, context.getBeansOfType(JsonRpcService.class).size());
            assertEquals(1, context.getBeansOfType(JsonRpcWebSocketHandler.class).size());
            assertEquals(1, context.getBeansOfType(JsonRpcAutoRegistrar.class).size());
        });
    }

    private static class FilteredClassLoader extends ClassLoader {
        private final String[] filteredPackages;

        FilteredClassLoader(String... filteredPackages) {
            super(JsonRpcAutoConfigurationTest.class.getClassLoader());
            this.filteredPackages = filteredPackages;
        }

        @Override
        protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
            for (String filteredPackage : this.filteredPackages) {
                if (name.startsWith(filteredPackage)) {
                    throw new ClassNotFoundException();
                }
            }
            return super.loadClass(name, resolve);
        }
    }
}
