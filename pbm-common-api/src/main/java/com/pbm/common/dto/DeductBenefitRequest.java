package com.pbm.common.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class DeductBenefitRequest {

    @NotBlank(message = "不能为空")
    @Size(max = 64, message = "最多 64 个字符")
    private String orderNo;

    @NotNull(message = "不能为空")
    @Positive(message = "必须大于 0")
    private Long memberId;

    @NotNull(message = "不能为空")
    @Positive(message = "必须大于 0")
    private Integer count;
}
