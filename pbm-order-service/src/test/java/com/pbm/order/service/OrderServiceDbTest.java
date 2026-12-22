package com.pbm.order.service;

import com.pbm.common.BusinessException;
import com.pbm.common.ErrorCode;
import com.pbm.order.client.MemberClient;
import com.pbm.order.config.OrderProperties;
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
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.transaction.support.TransactionSynchronizationManager;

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
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

@SpringBootTest
@ActiveProfiles("test")
class OrderServiceDbTest {

    private static final String OPERATOR = "13800000000";

    @Autowired
    private OrderService orderService;

    @Autowired
    private OrderProperties orderProperties;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @MockitoSpyBean
    private OrderLogMapper orderLogMapper;

    @MockitoBean
    private MemberClient memberClient;

    @Test
    @DisplayName("下单成功：状态是 DEDUCTED，记两条状态日志")
    void createOrder_deductsBenefit() {
        OrderVO order = orderService.createOrder(buildRequest(), OPERATOR);

        assertThat(order.getStatus()).isEqualTo("DEDUCTED");
        assertThat(selectLogs(order.getOrderNo())).containsExactly("null->INIT", "INIT->DEDUCTED");
        verify(memberClient).deduct(order.getOrderNo(), 1001L, 3, OPERATOR);
    }

    @Test
    @DisplayName("调用会员服务时：订单已提交，且不占着数据库事务")
    void createOrder_callsMemberOutsideTransaction() {
        CreateOrderRequest request = buildRequest();
        List<Boolean> inTransaction = new ArrayList<>();
        List<Integer> orderCount = new ArrayList<>();
        doAnswer(invocation -> {
            inTransaction.add(TransactionSynchronizationManager.isActualTransactionActive());
            orderCount.add(countOrders(request.getRequestId()));
            return null;
        }).when(memberClient).deduct(any(), any(), any(), any());

        orderService.createOrder(request, OPERATOR);

        assertThat(inTransaction).containsExactly(false);
        assertThat(orderCount).containsExactly(1);
    }

    @Test
    @DisplayName("会员服务明确拒绝：订单关闭并记下原因，重试也不再扣")
    void createOrder_closesWhenRefused() {
        CreateOrderRequest request = buildRequest();
        doThrow(new BusinessException(ErrorCode.BENEFIT_NOT_ENOUGH)).when(memberClient).deduct(any(), any(), any(), any());

        BusinessException e = assertThrows(BusinessException.class,
                () -> orderService.createOrder(request, OPERATOR));
        OrderVO replayed = orderService.createOrder(request, OPERATOR);

        assertThat(e.getErrorCode()).isEqualTo(ErrorCode.BENEFIT_NOT_ENOUGH);
        assertThat(replayed.getStatus()).isEqualTo("CLOSED");
        assertThat(replayed.getCloseReason()).isEqualTo("权益次数不足");
        verify(memberClient, times(1)).deduct(any(), any(), any(), any());
    }

    @Test
    @DisplayName("扣减结果不确定：订单留在 INIT，重试时用同一个订单号接着扣")
    void createOrder_resumesWhenResultUnknown() {
        CreateOrderRequest request = buildRequest();
        String orderNo = createInitOrder(request);
        assertThat(orderService.getOrder(orderNo).getStatus()).isEqualTo("INIT");

        doNothing().when(memberClient).deduct(any(), any(), any(), any());
        OrderVO order = orderService.createOrder(request, OPERATOR);

        assertThat(order.getOrderNo()).isEqualTo(orderNo);
        assertThat(order.getStatus()).isEqualTo("DEDUCTED");
        verify(memberClient, times(2)).deduct(orderNo, 1001L, 3, OPERATOR);
    }

    @Test
    @DisplayName("下单开关关闭：没收尾的订单仍能重试完成")
    void createOrder_resumesWhenDisabled() {
        CreateOrderRequest request = buildRequest();
        String orderNo = createInitOrder(request);
        doNothing().when(memberClient).deduct(any(), any(), any(), any());

        orderProperties.setCreateEnabled(false);
        try {
            OrderVO order = orderService.createOrder(request, OPERATOR);
            assertThat(order.getOrderNo()).isEqualTo(orderNo);
            assertThat(order.getStatus()).isEqualTo("DEDUCTED");
        } finally {
            orderProperties.setCreateEnabled(true);
        }
    }

    @Test
    @DisplayName("已扣减但本地没存上：订单留在 INIT，重试后变成 DEDUCTED")
    void createOrder_resumesWhenLocalUpdateFails() {
        CreateOrderRequest request = buildRequest();
        doThrow(new IllegalStateException("模拟日志写入失败")).when(orderLogMapper)
                .insert(argThat(log -> "DEDUCTED".equals(log.getToStatus())));

        assertThrows(IllegalStateException.class, () -> orderService.createOrder(request, OPERATOR));
        assertThat(selectStatus(request.getRequestId())).isEqualTo("INIT");

        reset(orderLogMapper);
        assertThat(orderService.createOrder(request, OPERATOR).getStatus()).isEqualTo("DEDUCTED");
    }

    @Test
    @DisplayName("扣减途中订单被关掉：返回 409002，不能返回成功")
    void createOrder_failsWhenClosedDuringDeduction() {
        CreateOrderRequest request = buildRequest();
        doAnswer(invocation -> orderService.closeOrder(invocation.getArgument(0), new CloseOrderRequest(), OPERATOR))
                .when(memberClient).deduct(any(), any(), any(), any());

        BusinessException e = assertThrows(BusinessException.class,
                () -> orderService.createOrder(request, OPERATOR));

        assertThat(e.getErrorCode()).isEqualTo(ErrorCode.ORDER_STATUS_INVALID);
        assertThat(selectStatus(request.getRequestId())).isEqualTo("CLOSED");
    }

    @Test
    @DisplayName("状态日志写入失败：订单也不保留，不会去扣权益")
    void createOrder_rollsBackWhenLogFails() {
        CreateOrderRequest request = buildRequest();
        doThrow(new IllegalStateException("模拟日志写入失败")).when(orderLogMapper).insert(any());

        assertThrows(IllegalStateException.class, () -> orderService.createOrder(request, OPERATOR));

        assertThat(countOrders(request.getRequestId())).isZero();
        verify(memberClient, never()).deduct(any(), any(), any(), any());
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
        assertThat(selectLogs(orderNos.iterator().next())).containsExactly("null->INIT", "INIT->DEDUCTED");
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
        String orderNo = createInitOrder(buildRequest());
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
        String orderNo = createInitOrder(buildRequest());
        doThrow(new IllegalStateException("模拟日志写入失败")).when(orderLogMapper).insert(any());

        assertThrows(IllegalStateException.class,
                () -> orderService.closeOrder(orderNo, new CloseOrderRequest(), OPERATOR));

        assertThat(orderService.getOrder(orderNo).getStatus()).isEqualTo("INIT");
    }

    private String createInitOrder(CreateOrderRequest request) {
        doThrow(new BusinessException(ErrorCode.DEDUCT_RESULT_UNKNOWN)).when(memberClient).deduct(any(), any(), any(), any());
        BusinessException e = assertThrows(BusinessException.class,
                () -> orderService.createOrder(request, OPERATOR));
        assertThat(e.getErrorCode()).isEqualTo(ErrorCode.DEDUCT_RESULT_UNKNOWN);
        return jdbcTemplate.queryForObject("SELECT order_no FROM t_order WHERE request_id = ?",
                String.class, request.getRequestId());
    }

    private String selectStatus(String requestId) {
        return jdbcTemplate.queryForObject("SELECT status FROM t_order WHERE request_id = ?", String.class, requestId);
    }

    private List<String> selectLogs(String orderNo) {
        return jdbcTemplate.queryForList("SELECT CONCAT(IFNULL(from_status, 'null'), '->', to_status)"
                + " FROM t_order_log WHERE order_no = ? ORDER BY id", String.class, orderNo);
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
