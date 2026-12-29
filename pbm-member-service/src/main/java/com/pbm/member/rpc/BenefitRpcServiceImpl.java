package com.pbm.member.rpc;

import com.pbm.common.ApiResponse;
import com.pbm.common.BusinessException;
import com.pbm.common.ErrorCode;
import com.pbm.common.dto.DeductBenefitRequest;
import com.pbm.common.rpc.BenefitRpcService;
import com.pbm.member.service.BenefitService;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import lombok.extern.slf4j.Slf4j;
import org.apache.dubbo.config.annotation.DubboService;

import java.util.ArrayList;
import java.util.List;

// Dubbo 请求不经过 Spring MVC：@Valid、拦截器、全局异常处理都不生效，要在这里自己做
@Slf4j
@DubboService
public class BenefitRpcServiceImpl implements BenefitRpcService {

    private final BenefitService benefitService;
    private final Validator validator;

    public BenefitRpcServiceImpl(BenefitService benefitService, Validator validator) {
        this.benefitService = benefitService;
        this.validator = validator;
    }

    @Override
    public ApiResponse<Void> deduct(DeductBenefitRequest request) {
        if (request == null) {
            return ApiResponse.fail(ErrorCode.PARAM_INVALID, "请求不能为空");
        }
        List<String> errors = new ArrayList<>();
        for (ConstraintViolation<DeductBenefitRequest> violation : validator.validate(request)) {
            errors.add(violation.getPropertyPath() + violation.getMessage());
        }
        if (!errors.isEmpty()) {
            return ApiResponse.fail(ErrorCode.PARAM_INVALID, String.join("; ", errors));
        }

        try {
            benefitService.deduct(request);
            return ApiResponse.ok(null);
        } catch (BusinessException e) {
            log.warn("业务异常 code={} message={}", e.getErrorCode().getCode(), e.getMessage());
            return ApiResponse.fail(e.getErrorCode(), "");
        } catch (Exception e) {
            log.error("未处理的异常 orderNo={}", request.getOrderNo(), e);
            return ApiResponse.fail(ErrorCode.SYSTEM_ERROR, "");
        }
    }
}
