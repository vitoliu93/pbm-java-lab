package com.pbm.order.service;

import com.pbm.order.common.BusinessException;
import com.pbm.order.common.ErrorCode;
import com.pbm.order.dto.CreateOrderRequest;
import com.pbm.order.entity.OrderDO;
import com.pbm.order.store.OrderStore;
import com.pbm.order.vo.OrderVO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

class OrderServiceTest {

    private final OrderStore orderStore = new OrderStore();
    private final OrderService orderService = new OrderService(orderStore);

    @Test
    @DisplayName("下单：总金额 = 单价 × 数量，状态为 INIT")
    void createOrder_calculatesTotalAmount() {
        OrderVO order = orderService.createOrder(buildRequest(), "13800000000");

        assertThat(order.getTotalAmount()).isEqualByComparingTo("3870.30");
        assertThat(order.getStatus()).isEqualTo("INIT");
    }

    @Test
    @DisplayName("下单：订单和操作人都存进去了")
    void createOrder_savesOrderWithOperator() {
        OrderVO order = orderService.createOrder(buildRequest(), "13800000000");

        OrderDO saved = orderStore.findByOrderNo(order.getOrderNo());
        assertThat(saved).isNotNull();
        assertThat(saved.getOperatorPhoneNo()).isEqualTo("13800000000");
    }

    @Test
    @DisplayName("查询：订单不存在时抛业务异常")
    void getOrder_throwsWhenNotFound() {
        BusinessException e = assertThrows(BusinessException.class,
                () -> orderService.getOrder("not-exist"));

        assertThat(e.getErrorCode()).isEqualTo(ErrorCode.ORDER_NOT_FOUND);
    }

    private CreateOrderRequest buildRequest() {
        CreateOrderRequest request = new CreateOrderRequest();
        request.setMemberId(1001L);
        request.setDrugName("阿达木单抗");
        request.setQuantity(3);
        request.setUnitPrice(new BigDecimal("1290.10"));
        return request;
    }
}
