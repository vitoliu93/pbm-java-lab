package com.pbm.order.service;

import com.pbm.order.common.BusinessException;
import com.pbm.order.common.ErrorCode;
import com.pbm.order.dto.CreateOrderRequest;
import com.pbm.order.entity.OrderDO;
import com.pbm.order.entity.OrderLogDO;
import com.pbm.order.mapper.OrderLogMapper;
import com.pbm.order.mapper.OrderMapper;
import com.pbm.order.vo.OrderVO;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

@Service
public class OrderService {

    private final OrderMapper orderMapper;
    private final OrderLogMapper orderLogMapper;

    public OrderService(OrderMapper orderMapper, OrderLogMapper orderLogMapper) {
        this.orderMapper = orderMapper;
        this.orderLogMapper = orderLogMapper;
    }

    @Transactional(rollbackFor = Exception.class)
    public OrderVO createOrder(CreateOrderRequest request, String operatorPhoneNo) {
        BigDecimal quantity = BigDecimal.valueOf(request.getQuantity());
        BigDecimal totalAmount = request.getUnitPrice()
                .multiply(quantity)
                .setScale(2, RoundingMode.HALF_UP);

        OrderDO order = new OrderDO();
        order.setOrderNo(UUID.randomUUID().toString());
        order.setRequestId(request.getRequestId());
        order.setMemberId(request.getMemberId());
        order.setDrugName(request.getDrugName());
        order.setQuantity(request.getQuantity());
        order.setUnitPrice(request.getUnitPrice());
        order.setTotalAmount(totalAmount);
        order.setStatus("INIT");
        order.setOperatorPhoneNo(operatorPhoneNo);
        order.setCreatedAt(LocalDateTime.now().truncatedTo(ChronoUnit.MILLIS));

        try {
            orderMapper.insert(order);
        } catch (DuplicateKeyException e) {
            return getExistingOrder(request, e);
        }

        OrderLogDO orderLog = new OrderLogDO();
        orderLog.setOrderNo(order.getOrderNo());
        orderLog.setToStatus(order.getStatus());
        orderLog.setOperatorPhoneNo(operatorPhoneNo);
        orderLog.setCreatedAt(order.getCreatedAt());
        orderLogMapper.insert(orderLog);

        return toVO(order);
    }

    private OrderVO getExistingOrder(CreateOrderRequest request, DuplicateKeyException e) {
        OrderDO existing = orderMapper.selectByRequestId(request.getRequestId());
        if (existing == null) {
            throw e;
        }
        boolean sameRequest = existing.getMemberId().equals(request.getMemberId())
                && existing.getDrugName().equals(request.getDrugName())
                && existing.getQuantity().equals(request.getQuantity())
                && existing.getUnitPrice().compareTo(request.getUnitPrice()) == 0;
        if (!sameRequest) {
            throw new BusinessException(ErrorCode.REQUEST_ID_CONFLICT);
        }
        return toVO(existing);
    }

    public OrderVO getOrder(String orderNo) {
        OrderDO order = orderMapper.selectByOrderNo(orderNo);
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
