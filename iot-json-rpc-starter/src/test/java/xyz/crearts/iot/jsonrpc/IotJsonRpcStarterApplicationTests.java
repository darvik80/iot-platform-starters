package xyz.crearts.iot.jsonrpc;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.TestPropertySource;
import xyz.crearts.iot.jsonrpc.config.JsonRpcAutoConfiguration;
import xyz.crearts.iot.jsonrpc.config.JsonRpcAutoRegistrar;
import xyz.crearts.iot.jsonrpc.config.JsonRpcHttpController;
import xyz.crearts.iot.jsonrpc.config.JsonRpcService;
import xyz.crearts.iot.jsonrpc.config.JsonRpcWebSocketHandler;
import xyz.crearts.iot.jsonrpc.rpc.JsonRpcDispatcher;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(classes = JsonRpcAutoConfiguration.class)
@TestPropertySource(properties = "spring.main.web-application-type=servlet")
class IotJsonRpcStarterApplicationTests {

    @Autowired
    private ApplicationContext applicationContext;

    @Test
    void contextLoads() {
        assertNotNull(applicationContext);
    }

    @Test
    void shouldCreateObjectMapperBean() {
        assertNotNull(applicationContext.getBean(ObjectMapper.class));
    }

    @Test
    void shouldCreateJsonRpcDispatcherBean() {
        JsonRpcDispatcher dispatcher = applicationContext.getBean(JsonRpcDispatcher.class);
        assertNotNull(dispatcher);
        assertTrue(dispatcher.has("ping"));
        assertTrue(dispatcher.has("echo"));
    }

    @Test
    void shouldCreateJsonRpcServiceBean() {
        assertNotNull(applicationContext.getBean(JsonRpcService.class));
    }

    @Test
    void shouldCreateJsonRpcWebSocketHandlerBean() {
        assertNotNull(applicationContext.getBean(JsonRpcWebSocketHandler.class));
    }

    @Test
    void shouldCreateJsonRpcHttpControllerBean() {
        assertNotNull(applicationContext.getBean(JsonRpcHttpController.class));
    }

    @Test
    void shouldCreateJsonRpcAutoRegistrarBean() {
        assertNotNull(applicationContext.getBean(JsonRpcAutoRegistrar.class));
    }
}
