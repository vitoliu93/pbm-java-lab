package com.pbm.order.entity;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
public class OrderLogDO {

    private Long id;
    private String orderNo;
    private String fromStatus;
    private String toStatus;
    private String operatorPhoneNo;
    private LocalDateTime createdAt;
}
