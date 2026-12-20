package com.pbm.order.service;

import com.pbm.order.common.BusinessException;
import com.pbm.order.common.ErrorCode;
import com.pbm.order.common.OrderStatus;
import com.pbm.order.dto.CloseOrderRequest;
import com.pbm.order.dto.CreateOrderRequest;
import com.pbm.order.dto.OrderQueryRequest;
import com.pbm.order.entity.OrderDO;
import com.pbm.order.entity.OrderLogDO;
import com.pbm.order.mapper.OrderLogMapper;
import com.pbm.order.mapper.OrderMapper;
import com.pbm.order.vo.OrderVO;
import com.pbm.order.vo.PageVO;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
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
        order.setStatus(OrderStatus.INIT.name());
        order.setOperatorPhoneNo(operatorPhoneNo);
        order.setCreatedAt(LocalDateTime.now().truncatedTo(ChronoUnit.MILLIS));
        order.setUpdatedAt(order.getCreatedAt());

        try {
            orderMapper.insert(order);
        } catch (DuplicateKeyException e) {
            return getExistingOrder(request, e);
        }

        insertLog(order.getOrderNo(), null, order.getStatus(), operatorPhoneNo, order.getCreatedAt());
        return toVO(order);
    }

    @Transactional(rollbackFor = Exception.class)
    public OrderVO closeOrder(String orderNo, CloseOrderRequest request, String operatorPhoneNo) {
        if (orderMapper.selectByOrderNo(orderNo) == null) {
            throw new BusinessException(ErrorCode.ORDER_NOT_FOUND);
        }

        OrderDO update = new OrderDO();
        update.setOrderNo(orderNo);
        update.setStatus(OrderStatus.CLOSED.name());
        update.setCloseReason(request.getReason());
        update.setUpdatedAt(LocalDateTime.now().truncatedTo(ChronoUnit.MILLIS));
        int updatedRows = orderMapper.updateSelective(update, OrderStatus.INIT.name());
        if (updatedRows == 0) {
            throw new BusinessException(ErrorCode.ORDER_STATUS_INVALID);
        }

        insertLog(orderNo, OrderStatus.INIT.name(), OrderStatus.CLOSED.name(), operatorPhoneNo, update.getUpdatedAt());
        return toVO(orderMapper.selectByOrderNo(orderNo));
    }

    public PageVO<OrderVO> queryOrders(OrderQueryRequest query) {
        String status = query.getStatus() == null ? null : query.getStatus().name();
        long offset = (query.getPageNo() - 1L) * query.getPageSize();

        List<OrderVO> list = new ArrayList<>();
        for (OrderDO order : orderMapper.selectByCondition(query.getMemberId(), status, offset, query.getPageSize())) {
            list.add(toVO(order));
        }

        PageVO<OrderVO> page = new PageVO<>();
        page.setTotal(orderMapper.countByCondition(query.getMemberId(), status));
        page.setPageNo(query.getPageNo());
        page.setPageSize(query.getPageSize());
        page.setList(list);
        return page;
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
        vo.setCloseReason(order.getCloseReason());
        vo.setCreatedAt(order.getCreatedAt());
        return vo;
    }
}
