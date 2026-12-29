package com.pbm.order.client;

import com.pbm.common.ApiResponse;
import com.pbm.common.dto.DeductBenefitRequest;
import com.pbm.common.rpc.BenefitRpcService;
import org.apache.dubbo.config.annotation.DubboReference;
import org.springframework.stereotype.Component;

@Component
public class MemberDubboClient {

    // retries 默认是 2，超时后会自动再发两次。写接口必须写成 0
    @DubboReference(timeout = 3000, retries = 0, check = false)
    private BenefitRpcService benefitRpcService;

    public ApiResponse<Void> deduct(DeductBenefitRequest request) {
        return benefitRpcService.deduct(request);
    }
}
