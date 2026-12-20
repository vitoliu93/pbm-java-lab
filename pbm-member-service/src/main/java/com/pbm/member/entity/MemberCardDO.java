package com.pbm.member.entity;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
public class MemberCardDO {

    private Long id;
    private String cardNo;
    private Long memberId;
    private Integer remainingCount;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
