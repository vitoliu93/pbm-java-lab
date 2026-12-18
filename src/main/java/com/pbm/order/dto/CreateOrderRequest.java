package com.pbm.order.dto;

import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
public class CreateOrderRequest {

    private Long memberId;
    private String drugName;
    private Integer quantity;
    private BigDecimal unitPrice;
}
