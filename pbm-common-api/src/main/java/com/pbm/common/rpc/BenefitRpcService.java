package com.pbm.common.rpc;

import com.pbm.common.ApiResponse;
import com.pbm.common.dto.DeductBenefitRequest;

public interface BenefitRpcService {

    ApiResponse<Void> deduct(DeductBenefitRequest request);
}
