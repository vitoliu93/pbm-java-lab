package com.pbm.order.mapper;

import com.pbm.order.entity.OrderDO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class OrderMapperTest {

    @Autowired
    private OrderMapper orderMapper;

    @Test
    @DisplayName("写入再读出，每个字段都一致")
    void insertThenSelect() {
        OrderDO order = new OrderDO();
        order.setOrderNo(UUID.randomUUID().toString());
        order.setRequestId(UUID.randomUUID().toString());
        order.setMemberId(1001L);
        order.setDrugName("阿达木单抗");
        order.setQuantity(3);
        order.setUnitPrice(new BigDecimal("1290.10"));
        order.setTotalAmount(new BigDecimal("3870.30"));
        order.setStatus("INIT");
        order.setOperatorPhoneNo("13800000000");
        order.setCreatedAt(LocalDateTime.of(2026, 1, 2, 3, 4, 5, 678_000_000));

        orderMapper.insert(order);
        OrderDO saved = orderMapper.selectByOrderNo(order.getOrderNo());

        assertThat(order.getId()).isNotNull();
        assertThat(saved).usingRecursiveComparison().isEqualTo(order);
        assertThat(orderMapper.selectByRequestId(order.getRequestId()))
                .usingRecursiveComparison().isEqualTo(order);
    }
}
