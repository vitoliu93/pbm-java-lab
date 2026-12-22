package com.pbm.order.config;

import com.pbm.order.client.MemberClient;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.util.TestPropertyValues;
import org.springframework.cloud.context.environment.EnvironmentChangeEvent;
import org.springframework.cloud.context.scope.refresh.RefreshScope;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;

import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@DirtiesContext
class ConfigRefreshTest {

    @Autowired
    private ConfigurableApplicationContext context;

    @Autowired
    private RefreshScope refreshScope;

    @Autowired
    private OrderProperties orderProperties;

    @Autowired
    private MemberClient memberClient;

    @Test
    @DisplayName("改下单开关：不重启就生效")
    void refresh_createEnabled() {
        changeConfig("pbm.order.create-enabled", "false");
        assertThat(orderProperties.isCreateEnabled()).isFalse();

        changeConfig("pbm.order.create-enabled", "true");
        assertThat(orderProperties.isCreateEnabled()).isTrue();
    }

    @Test
    @DisplayName("改会员服务地址：不重启就调用新地址")
    void refresh_memberUrl() throws Exception {
        AtomicInteger oldCount = new AtomicInteger();
        AtomicInteger newCount = new AtomicInteger();
        HttpServer oldServer = startServer(oldCount);
        HttpServer newServer = startServer(newCount);
        try {
            changeConfig("pbm.member.url", "http://127.0.0.1:" + oldServer.getAddress().getPort());
            memberClient.deduct("order-1", 1001L, 1, "13800000000");

            changeConfig("pbm.member.url", "http://127.0.0.1:" + newServer.getAddress().getPort());
            memberClient.deduct("order-2", 1001L, 1, "13800000000");

            assertThat(oldCount).hasValue(1);
            assertThat(newCount).hasValue(1);
        } finally {
            oldServer.stop(0);
            newServer.stop(0);
        }
    }

    // Nacos 推送新配置后，框架做的也是这三步
    private void changeConfig(String key, String value) {
        TestPropertyValues.of(key + "=" + value).applyTo(context);
        context.publishEvent(new EnvironmentChangeEvent(context, Set.of(key)));
        refreshScope.refreshAll();
    }

    private HttpServer startServer(AtomicInteger requestCount) throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/", exchange -> {
            requestCount.incrementAndGet();
            exchange.getRequestBody().readAllBytes();
            byte[] bytes = "{\"code\":\"200000\",\"success\":true}".getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });
        server.start();
        return server;
    }
}
