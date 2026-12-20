package com.pbm.order.entity;

import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
public class OrderDO {

    private Long id;
    private String orderNo;
    private String requestId;
    private Long memberId;
    private String drugName;
    private Integer quantity;
    private BigDecimal unitPrice;
    private BigDecimal totalAmount;
    private String status;
    private String closeReason;
    private String operatorPhoneNo;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
