package com.pbm.order.controller;

import com.pbm.order.common.ApiResponse;
import com.pbm.order.dto.CreateOrderRequest;
import com.pbm.order.service.OrderService;
import com.pbm.order.vo.OrderVO;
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

    @GetMapping("/{orderNo}")
    public ApiResponse<OrderVO> getOrder(@PathVariable String orderNo) {
        return ApiResponse.ok(orderService.getOrder(orderNo));
    }
}
