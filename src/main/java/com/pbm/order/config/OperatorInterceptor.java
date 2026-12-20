package com.pbm.order.config;

import com.pbm.order.common.BusinessException;
import com.pbm.order.common.ErrorCode;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Slf4j
@Component
public class OperatorInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String phoneNo = request.getHeader("X-Pbm-Operator-PhoneNo");
        String ssoType = request.getHeader("X-Pbm-Sso-Type");
        if (phoneNo == null || phoneNo.isBlank() || phoneNo.length() > 32) {
            throw new BusinessException(ErrorCode.OPERATOR_INVALID);
        }
        request.setAttribute("operatorPhoneNo", phoneNo);
        log.info("{} {} ssoType={}", request.getMethod(), request.getRequestURI(), ssoType);
        return true;
    }
}
