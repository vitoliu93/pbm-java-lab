package com.pbm.order.dto;

import com.pbm.order.common.OrderStatus;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class OrderQueryRequest {

    private Long memberId;

    private OrderStatus status;

    @Min(value = 1, message = "最小为 1")
    private int pageNo = 1;

    @Min(value = 1, message = "最小为 1")
    @Max(value = 100, message = "最大为 100")
    private int pageSize = 20;
}
