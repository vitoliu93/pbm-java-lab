package com.pbm.order.client;

import com.pbm.common.BusinessException;
import com.pbm.common.ErrorCode;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

class MemberClientTest {

    private final AtomicInteger requestCount = new AtomicInteger();
    private final CountDownLatch release = new CountDownLatch(1);
    private final ExecutorService pool = Executors.newCachedThreadPool();
    private HttpServer server;
    private MemberClient memberClient;

    private volatile int httpStatus = 200;
    private volatile String responseBody = "";
    private volatile boolean hang = false;
    private volatile String requestLine;
    private volatile String operator;
    private volatile String requestBody;

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.setExecutor(pool);
        server.createContext("/", exchange -> {
            requestCount.incrementAndGet();
            requestLine = exchange.getRequestMethod() + " " + exchange.getRequestURI();
            operator = exchange.getRequestHeaders().getFirst("X-Pbm-Operator-PhoneNo");
            requestBody = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            if (hang) {
                await();
            }
            byte[] bytes = responseBody.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(httpStatus, bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });
        server.start();
        memberClient = new MemberClient("http://127.0.0.1:" + server.getAddress().getPort(),
                Duration.ofSeconds(1), Duration.ofMillis(300), false, null);
    }

    @AfterEach
    void stopServer() {
        release.countDown();
        server.stop(0);
        pool.shutdownNow();
    }

    @Test
    @DisplayName("扣减成功：路径、操作人、请求体都传对")
    void deduct_success() {
        responseBody = "{\"code\":\"200000\",\"message\":\"消息处理成功\",\"subMessage\":\"\",\"result\":null,\"success\":true}";

        deduct();

        assertThat(requestLine).isEqualTo("POST /api/v1/inner/benefits/deduct");
        assertThat(operator).isEqualTo("13800000000");
        assertThat(requestBody).contains("\"orderNo\":\"order-1\"", "\"memberId\":1001", "\"count\":3");
    }

    @Test
    @DisplayName("会员服务明确拒绝：返回对应的业务错误")
    void deduct_refused() {
        assertThat(deductWithCode("409003")).isEqualTo(ErrorCode.BENEFIT_NOT_ENOUGH);
        assertThat(deductWithCode("409004")).isEqualTo(ErrorCode.MEMBER_CARD_FROZEN);
        assertThat(deductWithCode("404002")).isEqualTo(ErrorCode.MEMBER_CARD_NOT_FOUND);
    }

    @Test
    @DisplayName("没见过的错误码、HTTP 500、空响应、不是 JSON：都算结果不确定")
    void deduct_unexpectedResponse() {
        assertThat(deductWithCode("401001")).isEqualTo(ErrorCode.DEDUCT_RESULT_UNKNOWN);

        responseBody = "";
        assertThat(deductAndGetError()).isEqualTo(ErrorCode.DEDUCT_RESULT_UNKNOWN);
        responseBody = "<html>";
        assertThat(deductAndGetError()).isEqualTo(ErrorCode.DEDUCT_RESULT_UNKNOWN);
        httpStatus = 500;
        assertThat(deductWithCode("500000")).isEqualTo(ErrorCode.DEDUCT_RESULT_UNKNOWN);
    }

    @Test
    @DisplayName("会员服务一直不返回：到时间就停止等待，且只发一次请求")
    void deduct_readTimeout() {
        hang = true;

        ErrorCode errorCode = assertTimeoutPreemptively(Duration.ofSeconds(5), this::deductAndGetError);

        assertThat(errorCode).isEqualTo(ErrorCode.DEDUCT_RESULT_UNKNOWN);
        assertThat(requestCount.get()).isEqualTo(1);
    }

    @Test
    @DisplayName("会员服务没启动：算结果不确定")
    void deduct_connectionRefused() {
        server.stop(0);

        assertThat(deductAndGetError()).isEqualTo(ErrorCode.DEDUCT_RESULT_UNKNOWN);
    }

    private ErrorCode deductWithCode(String code) {
        responseBody = "{\"code\":\"" + code + "\",\"success\":false}";
        return deductAndGetError();
    }

    private ErrorCode deductAndGetError() {
        return assertThrows(BusinessException.class, this::deduct).getErrorCode();
    }

    private void deduct() {
        memberClient.deduct("order-1", 1001L, 3, "13800000000");
    }

    private void await() {
        try {
            release.await(10, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
