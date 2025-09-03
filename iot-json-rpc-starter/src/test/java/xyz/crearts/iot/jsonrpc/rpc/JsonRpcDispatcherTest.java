package xyz.crearts.iot.jsonrpc.rpc;

import com.fasterxml.jackson.databind.node.TextNode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("JsonRpcDispatcher Tests")
class JsonRpcDispatcherTest {

    private JsonRpcDispatcher dispatcher;

    @BeforeEach
    void setUp() {
        dispatcher = new JsonRpcDispatcher();
    }

    @Test
    @DisplayName("Should register and retrieve handler")
    void shouldRegisterAndRetrieveHandler() {
        // Given
        String method = "testMethod";
        JsonRpcHandler handler = params -> new TextNode("test response");

        // When
        dispatcher.register(method, handler);

        // Then
        assertTrue(dispatcher.has(method));
        assertEquals(handler, dispatcher.get(method));
    }

    @Test
    @DisplayName("Should return null for non-existent method")
    void shouldReturnNullForNonExistentMethod() {
        // Given
        String nonExistentMethod = "nonExistent";

        // When & Then
        assertFalse(dispatcher.has(nonExistentMethod));
        assertNull(dispatcher.get(nonExistentMethod));
    }

    @Test
    @DisplayName("Should handle multiple method registrations")
    void shouldHandleMultipleMethodRegistrations() {
        // Given
        JsonRpcHandler handler1 = params -> new TextNode("response1");
        JsonRpcHandler handler2 = params -> new TextNode("response2");

        // When
        dispatcher.register("method1", handler1);
        dispatcher.register("method2", handler2);

        // Then
        assertTrue(dispatcher.has("method1"));
        assertTrue(dispatcher.has("method2"));
        assertEquals(handler1, dispatcher.get("method1"));
        assertEquals(handler2, dispatcher.get("method2"));
    }

    @Test
    @DisplayName("Should override existing method handler")
    void shouldOverrideExistingMethodHandler() {
        // Given
        String method = "testMethod";
        JsonRpcHandler originalHandler = params -> new TextNode("original");
        JsonRpcHandler newHandler = params -> new TextNode("new");

        // When
        dispatcher.register(method, originalHandler);
        dispatcher.register(method, newHandler);

        // Then
        assertTrue(dispatcher.has(method));
        assertEquals(newHandler, dispatcher.get(method));
    }

    @Test
    @DisplayName("Should be thread-safe for concurrent access")
    void shouldBeThreadSafeForConcurrentAccess() throws InterruptedException {
        // Given
        int numberOfThreads = 10;
        Thread[] threads = new Thread[numberOfThreads];

        // When
        for (int i = 0; i < numberOfThreads; i++) {
            final int threadIndex = i;
            threads[i] = new Thread(() -> {
                String method = "method" + threadIndex;
                JsonRpcHandler handler = params -> new TextNode("response" + threadIndex);
                dispatcher.register(method, handler);
            });
            threads[i].start();
        }

        // Wait for all threads to complete
        for (Thread thread : threads) {
            thread.join();
        }

        // Then
        for (int i = 0; i < numberOfThreads; i++) {
            String method = "method" + i;
            assertTrue(dispatcher.has(method));
            assertNotNull(dispatcher.get(method));
        }
    }
}
