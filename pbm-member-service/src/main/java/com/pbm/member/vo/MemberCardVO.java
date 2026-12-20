package com.pbm.member.vo;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class MemberCardVO {

    private String cardNo;
    private Long memberId;
    private Integer remainingCount;
    private String status;
}
