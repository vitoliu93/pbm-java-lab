package com.pbm.order.dto;

import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CloseOrderRequest {

    @Size(max = 255, message = "最多 255 个字")
    private String reason;
}
