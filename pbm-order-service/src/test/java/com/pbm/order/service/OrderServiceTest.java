package com.pbm.order.service;

import com.pbm.common.BusinessException;
import com.pbm.common.ErrorCode;
import com.pbm.order.client.MemberClient;
import com.pbm.order.config.OrderProperties;
import com.pbm.order.dto.CreateOrderRequest;
import com.pbm.order.entity.OrderDO;
import com.pbm.order.mapper.OrderMapper;
import com.pbm.order.vo.OrderVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class OrderServiceTest {

    private final OrderMapper orderMapper = mock(OrderMapper.class);
    private final OrderTransactionService orderTransactionService = mock(OrderTransactionService.class);
    private final MemberClient memberClient = mock(MemberClient.class);
    private final OrderProperties orderProperties = new OrderProperties();
    private final OrderService orderService =
            new OrderService(orderMapper, orderTransactionService, memberClient, orderProperties);

    @BeforeEach
    void setUp() {
        doAnswer(invocation -> {
            OrderDO order = invocation.getArgument(0);
            when(orderMapper.selectByOrderNo(order.getOrderNo())).thenReturn(order);
            return null;
        }).when(orderTransactionService).insertOrder(any());
        when(orderTransactionService.changeStatus(any(), any(), any(), any(), any())).thenReturn(true);
    }

    @Test
    @DisplayName("下单：总金额 = 单价 × 数量，先存成 INIT")
    void createOrder_calculatesTotalAmount() {
        OrderVO order = orderService.createOrder(buildRequest(), "13800000000");

        assertThat(order.getTotalAmount()).isEqualByComparingTo("3870.30");
        assertThat(order.getStatus()).isEqualTo("INIT");
    }

    @Test
    @DisplayName("下单：保存的订单带有操作人")
    void createOrder_insertsOrderWithOperator() {
        OrderVO order = orderService.createOrder(buildRequest(), "13800000000");

        ArgumentCaptor<OrderDO> captor = ArgumentCaptor.forClass(OrderDO.class);
        verify(orderTransactionService).insertOrder(captor.capture());
        assertThat(captor.getValue().getOrderNo()).isEqualTo(order.getOrderNo());
        assertThat(captor.getValue().getOperatorPhoneNo()).isEqualTo("13800000000");
    }

    @Test
    @DisplayName("查询：订单不存在时抛业务异常")
    void getOrder_throwsWhenNotFound() {
        BusinessException e = assertThrows(BusinessException.class,
                () -> orderService.getOrder("not-exist"));

        assertThat(e.getErrorCode()).isEqualTo(ErrorCode.ORDER_NOT_FOUND);
    }

    @Test
    @DisplayName("下单开关关闭：新订单返回 503001，不写库也不扣权益")
    void createOrder_disabled() {
        orderProperties.setCreateEnabled(false);

        BusinessException e = assertThrows(BusinessException.class,
                () -> orderService.createOrder(buildRequest(), "13800000000"));

        assertThat(e.getErrorCode()).isEqualTo(ErrorCode.ORDER_CREATE_DISABLED);
        verifyNoInteractions(orderTransactionService, memberClient);
    }

    private CreateOrderRequest buildRequest() {
        CreateOrderRequest request = new CreateOrderRequest();
        request.setRequestId("req-1");
        request.setMemberId(1001L);
        request.setDrugName("阿达木单抗");
        request.setQuantity(3);
        request.setUnitPrice(new BigDecimal("1290.10"));
        return request;
    }
}
