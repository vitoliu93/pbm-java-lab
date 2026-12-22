package com.pbm.order.service;

import com.pbm.order.common.OrderStatus;
import com.pbm.order.entity.OrderDO;
import com.pbm.order.entity.OrderLogDO;
import com.pbm.order.mapper.OrderLogMapper;
import com.pbm.order.mapper.OrderMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

@Service
public class OrderTransactionService {

    private final OrderMapper orderMapper;
    private final OrderLogMapper orderLogMapper;

    public OrderTransactionService(OrderMapper orderMapper, OrderLogMapper orderLogMapper) {
        this.orderMapper = orderMapper;
        this.orderLogMapper = orderLogMapper;
    }

    @Transactional(rollbackFor = Exception.class)
    public void insertOrder(OrderDO order) {
        orderMapper.insert(order);
        insertLog(order.getOrderNo(), null, order.getStatus(), order.getOperatorPhoneNo(), order.getCreatedAt());
    }

    @Transactional(rollbackFor = Exception.class)
    public boolean changeStatus(String orderNo, OrderStatus from, OrderStatus to,
                                String closeReason, String operatorPhoneNo) {
        OrderDO update = new OrderDO();
        update.setOrderNo(orderNo);
        update.setStatus(to.name());
        update.setCloseReason(closeReason);
        update.setUpdatedAt(LocalDateTime.now().truncatedTo(ChronoUnit.MILLIS));
        int updatedRows = orderMapper.updateSelective(update, from.name());
        if (updatedRows == 0) {
            return false;
        }
        insertLog(orderNo, from.name(), to.name(), operatorPhoneNo, update.getUpdatedAt());
        return true;
    }

    private void insertLog(String orderNo, String fromStatus, String toStatus,
                           String operatorPhoneNo, LocalDateTime createdAt) {
        OrderLogDO orderLog = new OrderLogDO();
        orderLog.setOrderNo(orderNo);
        orderLog.setFromStatus(fromStatus);
        orderLog.setToStatus(toStatus);
        orderLog.setOperatorPhoneNo(operatorPhoneNo);
        orderLog.setCreatedAt(createdAt);
        orderLogMapper.insert(orderLog);
    }
}
