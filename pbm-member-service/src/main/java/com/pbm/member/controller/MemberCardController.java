package com.pbm.member.controller;

import com.pbm.common.ApiResponse;
import com.pbm.member.service.MemberCardService;
import com.pbm.member.vo.MemberCardVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/members")
public class MemberCardController {

    private final MemberCardService memberCardService;

    public MemberCardController(MemberCardService memberCardService) {
        this.memberCardService = memberCardService;
    }

    @GetMapping("/{memberId}/card")
    public ApiResponse<MemberCardVO> getCard(@PathVariable Long memberId) {
        return ApiResponse.ok(memberCardService.getCard(memberId));
    }
}
