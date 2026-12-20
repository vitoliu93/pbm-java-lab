package com.pbm.order.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
public class CreateOrderRequest {

    @NotBlank(message = "不能为空")
    @Size(max = 64, message = "最多 64 个字符")
    private String requestId;

    @NotNull(message = "不能为空")
    @Positive(message = "必须大于 0")
    private Long memberId;

    @NotBlank(message = "不能为空")
    @Size(max = 128, message = "最多 128 个字")
    private String drugName;

    @NotNull(message = "不能为空")
    @Positive(message = "必须大于 0")
    private Integer quantity;

    @NotNull(message = "不能为空")
    @Positive(message = "必须大于 0")
    @Digits(integer = 10, fraction = 2, message = "最多 10 位整数、2 位小数")
    private BigDecimal unitPrice;
}
