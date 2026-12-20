package com.pbm.order.vo;

import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
public class OrderVO {

    private String orderNo;
    private Long memberId;
    private String drugName;
    private Integer quantity;
    private BigDecimal unitPrice;
    private BigDecimal totalAmount;
    private String status;
    private String closeReason;
    private LocalDateTime createdAt;
}
