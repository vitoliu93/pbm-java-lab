package com.pbm.order.client;

import com.pbm.common.ApiResponse;
import com.pbm.common.BusinessException;
import com.pbm.common.ErrorCode;
import com.pbm.common.dto.DeductBenefitRequest;
import com.pbm.common.rpc.BenefitRpcService;
import org.apache.dubbo.config.ApplicationConfig;
import org.apache.dubbo.config.ProtocolConfig;
import org.apache.dubbo.config.RegistryConfig;
import org.apache.dubbo.config.ServiceConfig;
import org.apache.dubbo.rpc.model.FrameworkModel;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.io.IOException;
import java.net.ServerSocket;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest(properties = "pbm.member.use-dubbo=true")
@ActiveProfiles("test")
@DirtiesContext
class MemberDubboClientTest {

    private static final AtomicInteger REQUEST_COUNT = new AtomicInteger();
    private static final FrameworkModel PROVIDER = new FrameworkModel();
    private static volatile DeductBenefitRequest received;
    private static volatile ApiResponse<Void> response;
    private static volatile long delayMillis;

    @Autowired
    private MemberClient memberClient;

    @DynamicPropertySource
    static void startProvider(DynamicPropertyRegistry registry) throws IOException {
        int port;
        try (ServerSocket socket = new ServerSocket(0)) {
            port = socket.getLocalPort();
        }
        ApplicationConfig application = new ApplicationConfig("fake-member");
        application.setQosEnable(false);
        application.setShutwait("300");
        ServiceConfig<BenefitRpcService> service = new ServiceConfig<>(PROVIDER.newApplication().newModule());
        service.setApplication(application);
        service.setRegistry(new RegistryConfig("N/A"));
        service.setProtocol(new ProtocolConfig("dubbo", port));
        service.setInterface(BenefitRpcService.class);
        service.setRef(MemberDubboClientTest::handle);
        service.export();
        registry.add("dubbo.reference." + BenefitRpcService.class.getName() + ".url",
                () -> "dubbo://127.0.0.1:" + port);
    }

    private static ApiResponse<Void> handle(DeductBenefitRequest request) {
        REQUEST_COUNT.incrementAndGet();
        received = request;
        try {
            Thread.sleep(delayMillis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        return response;
    }

    @BeforeEach
    void reset() {
        REQUEST_COUNT.set(0);
        delayMillis = 0;
        response = ApiResponse.ok(null);
    }

    @AfterAll
    static void stopProvider() {
        PROVIDER.destroy();
    }

    @Test
    @DisplayName("Dubbo 扣减成功：参数经过网络后不变")
    void deduct_success() {
        deduct();

        assertThat(REQUEST_COUNT).hasValue(1);
        assertThat(received.getOrderNo()).isEqualTo("order-1");
        assertThat(received.getMemberId()).isEqualTo(1001L);
        assertThat(received.getCount()).isEqualTo(3);
    }

    @Test
    @DisplayName("Dubbo 明确拒绝：和 HTTP 返回同样的业务错误")
    void deduct_refused() {
        response = ApiResponse.fail(ErrorCode.MEMBER_CARD_FROZEN, "");

        BusinessException e = assertThrows(BusinessException.class, this::deduct);

        assertThat(e.getErrorCode()).isEqualTo(ErrorCode.MEMBER_CARD_FROZEN);
    }

    @Test
    @DisplayName("Dubbo 超时：算结果不确定，且只发一次请求")
    void deduct_timeoutWithoutRetry() throws Exception {
        delayMillis = 3500;

        BusinessException e = assertThrows(BusinessException.class, this::deduct);
        Thread.sleep(500);

        assertThat(e.getErrorCode()).isEqualTo(ErrorCode.DEDUCT_RESULT_UNKNOWN);
        assertThat(REQUEST_COUNT).hasValue(1);
    }

    private void deduct() {
        memberClient.deduct("order-1", 1001L, 3, "13800000000");
    }
}
