package com.pbm.order.service;

import com.pbm.common.BusinessException;
import com.pbm.common.ErrorCode;
import com.pbm.order.client.MemberClient;
import com.pbm.order.common.OrderStatus;
import com.pbm.order.config.OrderProperties;
import com.pbm.order.dto.CloseOrderRequest;
import com.pbm.order.dto.CreateOrderRequest;
import com.pbm.order.dto.OrderQueryRequest;
import com.pbm.order.entity.OrderDO;
import com.pbm.order.mapper.OrderMapper;
import com.pbm.order.vo.OrderVO;
import com.pbm.order.vo.PageVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
public class OrderService {

    private final OrderMapper orderMapper;
    private final OrderTransactionService orderTransactionService;
    private final MemberClient memberClient;
    private final OrderProperties orderProperties;

    public OrderService(OrderMapper orderMapper, OrderTransactionService orderTransactionService,
                        MemberClient memberClient, OrderProperties orderProperties) {
        this.orderMapper = orderMapper;
        this.orderTransactionService = orderTransactionService;
        this.memberClient = memberClient;
        this.orderProperties = orderProperties;
    }

    public OrderVO createOrder(CreateOrderRequest request, String operatorPhoneNo) {
        // 只拦新订单。已有订单的重试要放行，否则扣减结果未确定的订单没法收尾
        if (!orderProperties.isCreateEnabled() && orderMapper.selectByRequestId(request.getRequestId()) == null) {
            throw new BusinessException(ErrorCode.ORDER_CREATE_DISABLED);
        }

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
            orderTransactionService.insertOrder(order);
        } catch (DuplicateKeyException e) {
            order = getExistingOrder(request, e);
            if (!OrderStatus.INIT.name().equals(order.getStatus())) {
                return toVO(order);
            }
        }

        deductBenefit(order, operatorPhoneNo);
        return getOrder(order.getOrderNo());
    }

    // 这里要等会员服务返回，不能放进事务
    private void deductBenefit(OrderDO order, String operatorPhoneNo) {
        String orderNo = order.getOrderNo();
        try {
            memberClient.deduct(orderNo, order.getMemberId(), order.getQuantity(), operatorPhoneNo);
        } catch (BusinessException e) {
            if (e.getErrorCode() != ErrorCode.DEDUCT_RESULT_UNKNOWN) {
                orderTransactionService.changeStatus(orderNo, OrderStatus.INIT, OrderStatus.CLOSED,
                        e.getMessage(), operatorPhoneNo);
            }
            throw e;
        }

        boolean changed = orderTransactionService.changeStatus(orderNo, OrderStatus.INIT, OrderStatus.DEDUCTED,
                null, operatorPhoneNo);
        if (!changed && !OrderStatus.DEDUCTED.name().equals(getOrder(orderNo).getStatus())) {
            log.error("权益已扣减，但订单已不是 INIT，需要人工核对 orderNo={}", orderNo);
            throw new BusinessException(ErrorCode.ORDER_STATUS_INVALID);
        }
    }

    public OrderVO closeOrder(String orderNo, CloseOrderRequest request, String operatorPhoneNo) {
        if (orderMapper.selectByOrderNo(orderNo) == null) {
            throw new BusinessException(ErrorCode.ORDER_NOT_FOUND);
        }
        boolean changed = orderTransactionService.changeStatus(orderNo, OrderStatus.INIT, OrderStatus.CLOSED,
                request.getReason(), operatorPhoneNo);
        if (!changed) {
            throw new BusinessException(ErrorCode.ORDER_STATUS_INVALID);
        }
        return getOrder(orderNo);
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

    private OrderDO getExistingOrder(CreateOrderRequest request, DuplicateKeyException e) {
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
        return existing;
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
