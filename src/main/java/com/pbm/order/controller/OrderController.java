package com.pbm.order.controller;

import com.pbm.order.common.ApiResponse;
import com.pbm.order.dto.CloseOrderRequest;
import com.pbm.order.dto.CreateOrderRequest;
import com.pbm.order.dto.OrderQueryRequest;
import com.pbm.order.service.OrderService;
import com.pbm.order.vo.OrderVO;
import com.pbm.order.vo.PageVO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping
    public ApiResponse<OrderVO> createOrder(@Valid @RequestBody CreateOrderRequest request,
                                            @RequestAttribute String operatorPhoneNo) {
        return ApiResponse.ok(orderService.createOrder(request, operatorPhoneNo));
    }

    @GetMapping
    public ApiResponse<PageVO<OrderVO>> queryOrders(@Valid OrderQueryRequest query) {
        return ApiResponse.ok(orderService.queryOrders(query));
    }

    @PostMapping("/{orderNo}/close")
    public ApiResponse<OrderVO> closeOrder(@PathVariable String orderNo,
                                           @Valid @RequestBody CloseOrderRequest request,
                                           @RequestAttribute String operatorPhoneNo) {
        return ApiResponse.ok(orderService.closeOrder(orderNo, request, operatorPhoneNo));
    }

    @GetMapping("/{orderNo}")
    public ApiResponse<OrderVO> getOrder(@PathVariable String orderNo) {
        return ApiResponse.ok(orderService.getOrder(orderNo));
    }
}
