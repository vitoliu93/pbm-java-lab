package com.pbm.order.mapper;

import com.pbm.order.entity.OrderDO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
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
        OrderDO order = insertOrder(1001L, "INIT", "测试原因");

        assertThat(order.getId()).isNotNull();
        assertThat(orderMapper.selectByOrderNo(order.getOrderNo()))
                .usingRecursiveComparison().isEqualTo(order);
        assertThat(orderMapper.selectByRequestId(order.getRequestId()))
                .usingRecursiveComparison().isEqualTo(order);
    }

    @Test
    @DisplayName("条件查询：传了的条件才生效，按新到旧排，分页正确")
    void selectByCondition() {
        long memberId = System.nanoTime();
        OrderDO first = insertOrder(memberId, "INIT", null);
        OrderDO second = insertOrder(memberId, "CLOSED", null);
        OrderDO third = insertOrder(memberId, "INIT", null);

        assertThat(orderNos(memberId, null, 0, 10))
                .containsExactly(third.getOrderNo(), second.getOrderNo(), first.getOrderNo());
        assertThat(orderNos(memberId, "INIT", 0, 10))
                .containsExactly(third.getOrderNo(), first.getOrderNo());
        assertThat(orderNos(memberId, null, 2, 2)).containsExactly(first.getOrderNo());
        assertThat(orderNos(null, "CLOSED", 0, 1)).containsExactly(second.getOrderNo());
        assertThat(orderNos(null, null, 0, 1)).containsExactly(third.getOrderNo());
        assertThat(orderMapper.countByCondition(memberId, null)).isEqualTo(3);
        assertThat(orderMapper.countByCondition(memberId, "INIT")).isEqualTo(2);
    }

    @Test
    @DisplayName("部分更新：没传的字段保持原值")
    void updateSelective_keepsMissingFields() {
        OrderDO order = insertOrder(1001L, "INIT", "原来的原因");
        LocalDateTime updatedAt = LocalDateTime.of(2026, 5, 6, 7, 8, 9);

        int rows = orderMapper.updateSelective(buildUpdate(order.getOrderNo(), updatedAt), "INIT");

        order.setStatus("CLOSED");
        order.setUpdatedAt(updatedAt);
        assertThat(rows).isEqualTo(1);
        assertThat(orderMapper.selectByOrderNo(order.getOrderNo()))
                .usingRecursiveComparison().isEqualTo(order);
    }

    @Test
    @DisplayName("部分更新：当前状态不符时一行都不改")
    void updateSelective_checksCurrentStatus() {
        OrderDO order = insertOrder(1001L, "CLOSED", null);

        int rows = orderMapper.updateSelective(buildUpdate(order.getOrderNo(), LocalDateTime.now()), "INIT");

        assertThat(rows).isZero();
        assertThat(orderMapper.selectByOrderNo(order.getOrderNo()))
                .usingRecursiveComparison().isEqualTo(order);
    }

    private List<String> orderNos(Long memberId, String status, long offset, int limit) {
        return orderMapper.selectByCondition(memberId, status, offset, limit)
                .stream().map(OrderDO::getOrderNo).toList();
    }

    private OrderDO buildUpdate(String orderNo, LocalDateTime updatedAt) {
        OrderDO update = new OrderDO();
        update.setOrderNo(orderNo);
        update.setStatus("CLOSED");
        update.setUpdatedAt(updatedAt);
        return update;
    }

    private OrderDO insertOrder(Long memberId, String status, String closeReason) {
        OrderDO order = new OrderDO();
        order.setOrderNo(UUID.randomUUID().toString());
        order.setRequestId(UUID.randomUUID().toString());
        order.setMemberId(memberId);
        order.setDrugName("阿达木单抗");
        order.setQuantity(3);
        order.setUnitPrice(new BigDecimal("1290.10"));
        order.setTotalAmount(new BigDecimal("3870.30"));
        order.setStatus(status);
        order.setCloseReason(closeReason);
        order.setOperatorPhoneNo("13800000000");
        order.setCreatedAt(LocalDateTime.of(2026, 1, 2, 3, 4, 5, 678_000_000));
        order.setUpdatedAt(LocalDateTime.of(2026, 2, 3, 4, 5, 6, 789_000_000));
        orderMapper.insert(order);
        return order;
    }
}
