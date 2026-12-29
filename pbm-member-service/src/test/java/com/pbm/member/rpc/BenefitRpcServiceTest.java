package com.pbm.member.rpc;

import com.pbm.common.ApiResponse;
import com.pbm.common.BusinessException;
import com.pbm.common.ErrorCode;
import com.pbm.common.dto.DeductBenefitRequest;
import com.pbm.common.rpc.BenefitRpcService;
import com.pbm.member.service.BenefitService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@SpringBootTest
@ActiveProfiles("test")
class BenefitRpcServiceTest {

    @Autowired
    private BenefitRpcService benefitRpcService;

    @MockitoBean
    private BenefitService benefitService;

    @Test
    @DisplayName("参数正确：交给 BenefitService 扣减")
    void deduct() {
        DeductBenefitRequest request = buildRequest(3);

        assertThat(benefitRpcService.deduct(request).isSuccess()).isTrue();
        verify(benefitService).deduct(request);
    }

    @Test
    @DisplayName("次数为负数、请求为空：返回 400001，不会去扣减")
    void deduct_invalidRequest() {
        ApiResponse<Void> response = benefitRpcService.deduct(buildRequest(-1));

        assertThat(response.getCode()).isEqualTo("400001");
        assertThat(response.getSubMessage()).isEqualTo("count必须大于 0");
        assertThat(benefitRpcService.deduct(null).getCode()).isEqualTo("400001");
        verifyNoInteractions(benefitService);
    }

    @Test
    @DisplayName("业务异常返回对应错误码，其他异常返回 500000")
    void deduct_exceptions() {
        doThrow(new BusinessException(ErrorCode.BENEFIT_NOT_ENOUGH)).when(benefitService).deduct(any());
        assertThat(benefitRpcService.deduct(buildRequest(3)).getCode()).isEqualTo("409003");

        doThrow(new IllegalStateException("模拟数据库故障")).when(benefitService).deduct(any());
        assertThat(benefitRpcService.deduct(buildRequest(3)).getCode()).isEqualTo("500000");
    }

    private DeductBenefitRequest buildRequest(int count) {
        DeductBenefitRequest request = new DeductBenefitRequest();
        request.setOrderNo("order-1");
        request.setMemberId(1001L);
        request.setCount(count);
        return request;
    }
}
