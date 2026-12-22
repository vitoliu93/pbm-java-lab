package com.pbm.member.controller;

import com.pbm.common.ApiResponse;
import com.pbm.common.dto.DeductBenefitRequest;
import com.pbm.member.service.BenefitService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/inner/benefits")
public class InnerBenefitController {

    private final BenefitService benefitService;

    public InnerBenefitController(BenefitService benefitService) {
        this.benefitService = benefitService;
    }

    @PostMapping("/deduct")
    public ApiResponse<Void> deduct(@Valid @RequestBody DeductBenefitRequest request) {
        benefitService.deduct(request);
        return ApiResponse.ok(null);
    }
}
