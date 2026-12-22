package com.pbm.member.entity;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
public class BenefitRecordDO {

    private Long id;
    private String orderNo;
    private Long memberId;
    private Integer count;
    private LocalDateTime createdAt;
}
