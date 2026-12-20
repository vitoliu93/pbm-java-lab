package com.pbm.order.service;

import com.pbm.order.common.BusinessException;
import com.pbm.order.common.ErrorCode;
import com.pbm.order.dto.CreateOrderRequest;
import com.pbm.order.entity.OrderDO;
import com.pbm.order.store.OrderStore;
import com.pbm.order.vo.OrderVO;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.UUID;

@Service
public class OrderService {

    private final OrderStore orderStore;

    public OrderService(OrderStore orderStore) {
        this.orderStore = orderStore;
    }

    public OrderVO createOrder(CreateOrderRequest request, String operatorPhoneNo) {
        BigDecimal quantity = BigDecimal.valueOf(request.getQuantity());
        BigDecimal totalAmount = request.getUnitPrice()
                .multiply(quantity)
                .setScale(2, RoundingMode.HALF_UP);

        OrderDO order = new OrderDO();
        order.setOrderNo(UUID.randomUUID().toString());
        order.setMemberId(request.getMemberId());
        order.setDrugName(request.getDrugName());
        order.setQuantity(request.getQuantity());
        order.setUnitPrice(request.getUnitPrice());
        order.setTotalAmount(totalAmount);
        order.setStatus("INIT");
        order.setOperatorPhoneNo(operatorPhoneNo);
        order.setCreatedAt(LocalDateTime.now());

        orderStore.save(order);
        return toVO(order);
    }

    public OrderVO getOrder(String orderNo) {
        OrderDO order = orderStore.findByOrderNo(orderNo);
        if (order == null) {
            throw new BusinessException(ErrorCode.ORDER_NOT_FOUND);
        }
        return toVO(order);
    }

    private OrderVO toVO(OrderDO order) {
        OrderVO vo = new OrderVO();
        vo.setOrderNo(order.getOrderNo());
        vo.setMemberId(order.getMemberId());
        vo.setDrugName(order.getDrugName());
        vo.setQuantity(order.getQuantity());
        vo.setUnitPrice(order.getUnitPrice());
        vo.setTotalAmount(order.getTotalAmount());
        vo.setStatus(order.getStatus());
        vo.setCreatedAt(order.getCreatedAt());
        return vo;
    }
}
