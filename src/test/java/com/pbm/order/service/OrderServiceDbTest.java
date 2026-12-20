package com.pbm.order.service;

import com.pbm.order.common.BusinessException;
import com.pbm.order.common.ErrorCode;
import com.pbm.order.dto.CloseOrderRequest;
import com.pbm.order.dto.CreateOrderRequest;
import com.pbm.order.mapper.OrderLogMapper;
import com.pbm.order.vo.OrderVO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;

@SpringBootTest
@ActiveProfiles("test")
class OrderServiceDbTest {

    private static final String OPERATOR = "13800000000";

    @Autowired
    private OrderService orderService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @MockitoSpyBean
    private OrderLogMapper orderLogMapper;

    @Test
    @DisplayName("下单：同时写入订单和状态日志")
    void createOrder_writesOrderAndLog() {
        OrderVO order = orderService.createOrder(buildRequest(), OPERATOR);

        Map<String, Object> log = jdbcTemplate.queryForMap(
                "SELECT * FROM t_order_log WHERE order_no = ?", order.getOrderNo());
        assertThat(log.get("from_status")).isNull();
        assertThat(log.get("to_status")).isEqualTo("INIT");
        assertThat(log.get("operator_phone_no")).isEqualTo(OPERATOR);
    }

    @Test
    @DisplayName("状态日志写入失败：订单也不保留")
    void createOrder_rollsBackWhenLogFails() {
        CreateOrderRequest request = buildRequest();
        doThrow(new IllegalStateException("模拟日志写入失败")).when(orderLogMapper).insert(any());

        assertThrows(IllegalStateException.class, () -> orderService.createOrder(request, OPERATOR));

        assertThat(countOrders(request.getRequestId())).isZero();
    }

    @Test
    @DisplayName("同一请求 10 个并发：只生成一笔订单，都返回同一个订单号")
    void createOrder_concurrentDuplicates() throws Exception {
        CreateOrderRequest request = buildRequest();
        ExecutorService pool = Executors.newFixedThreadPool(10);
        List<Future<OrderVO>> futures = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            futures.add(pool.submit(() -> orderService.createOrder(request, OPERATOR)));
        }
        Set<String> orderNos = new HashSet<>();
        for (Future<OrderVO> future : futures) {
            orderNos.add(future.get().getOrderNo());
        }
        pool.shutdown();

        assertThat(orderNos).hasSize(1);
        assertThat(countOrders(request.getRequestId())).isEqualTo(1);
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM t_order_log WHERE order_no = ?",
                Integer.class, orderNos.iterator().next())).isEqualTo(1);
    }

    @Test
    @DisplayName("同一个 requestId 换了内容：409001，不返回别人的订单")
    void createOrder_rejectsReusedRequestId() {
        CreateOrderRequest request = buildRequest();
        orderService.createOrder(request, OPERATOR);
        request.setQuantity(5);

        BusinessException e = assertThrows(BusinessException.class,
                () -> orderService.createOrder(request, OPERATOR));

        assertThat(e.getErrorCode()).isEqualTo(ErrorCode.REQUEST_ID_CONFLICT);
    }

    @Test
    @DisplayName("10 个人同时关同一笔订单：只有一个成功，只记一条关单日志")
    void closeOrder_concurrent() throws Exception {
        String orderNo = orderService.createOrder(buildRequest(), OPERATOR).getOrderNo();
        ExecutorService pool = Executors.newFixedThreadPool(10);
        List<Future<Boolean>> futures = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            futures.add(pool.submit(() -> {
                try {
                    orderService.closeOrder(orderNo, new CloseOrderRequest(), OPERATOR);
                    return true;
                } catch (BusinessException e) {
                    assertThat(e.getErrorCode()).isEqualTo(ErrorCode.ORDER_STATUS_INVALID);
                    return false;
                }
            }));
        }
        int successCount = 0;
        for (Future<Boolean> future : futures) {
            if (future.get()) {
                successCount++;
            }
        }
        pool.shutdown();

        assertThat(successCount).isEqualTo(1);
        assertThat(countCloseLogs(orderNo)).isEqualTo(1);
    }

    @Test
    @DisplayName("关单日志写入失败：订单状态退回 INIT")
    void closeOrder_rollsBackWhenLogFails() {
        String orderNo = orderService.createOrder(buildRequest(), OPERATOR).getOrderNo();
        doThrow(new IllegalStateException("模拟日志写入失败")).when(orderLogMapper).insert(any());

        assertThrows(IllegalStateException.class,
                () -> orderService.closeOrder(orderNo, new CloseOrderRequest(), OPERATOR));

        assertThat(orderService.getOrder(orderNo).getStatus()).isEqualTo("INIT");
    }

    private Integer countCloseLogs(String orderNo) {
        return jdbcTemplate.queryForObject("SELECT COUNT(*) FROM t_order_log WHERE order_no = ?"
                + " AND from_status = 'INIT' AND to_status = 'CLOSED'", Integer.class, orderNo);
    }

    private Integer countOrders(String requestId) {
        return jdbcTemplate.queryForObject("SELECT COUNT(*) FROM t_order WHERE request_id = ?",
                Integer.class, requestId);
    }

    private CreateOrderRequest buildRequest() {
        CreateOrderRequest request = new CreateOrderRequest();
        request.setRequestId(UUID.randomUUID().toString());
        request.setMemberId(1001L);
        request.setDrugName("阿达木单抗");
        request.setQuantity(3);
        request.setUnitPrice(new BigDecimal("1290.10"));
        return request;
    }
}
