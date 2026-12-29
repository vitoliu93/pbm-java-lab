package com.pbm.order.client;

import com.pbm.common.ApiResponse;
import com.pbm.common.BusinessException;
import com.pbm.common.ErrorCode;
import com.pbm.common.dto.DeductBenefitRequest;
import lombok.extern.slf4j.Slf4j;
import org.apache.dubbo.rpc.RpcException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;

@Slf4j
@Component
@RefreshScope
public class MemberClient {

    private static final List<ErrorCode> REFUSED_CODES = List.of(
            ErrorCode.MEMBER_CARD_NOT_FOUND,
            ErrorCode.MEMBER_CARD_FROZEN,
            ErrorCode.BENEFIT_NOT_ENOUGH);

    private final RestClient restClient;
    private final MemberDubboClient memberDubboClient;
    private final boolean useDubbo;

    public MemberClient(@Value("${pbm.member.url}") String url,
                        @Value("${pbm.member.connect-timeout}") Duration connectTimeout,
                        @Value("${pbm.member.read-timeout}") Duration readTimeout,
                        @Value("${pbm.member.use-dubbo}") boolean useDubbo,
                        MemberDubboClient memberDubboClient) {
        HttpClient httpClient = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(connectTimeout)
                .build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(readTimeout);
        this.restClient = RestClient.builder().baseUrl(url).requestFactory(requestFactory).build();
        this.useDubbo = useDubbo;
        this.memberDubboClient = memberDubboClient;
        log.info("会员服务客户端已创建 useDubbo={} url={} connectTimeout={} readTimeout={}",
                useDubbo, url, connectTimeout, readTimeout);
    }

    public void deduct(String orderNo, Long memberId, Integer count, String operatorPhoneNo) {
        DeductBenefitRequest request = new DeductBenefitRequest();
        request.setOrderNo(orderNo);
        request.setMemberId(memberId);
        request.setCount(count);

        ApiResponse<Void> response;
        try {
            if (useDubbo) {
                response = memberDubboClient.deduct(request);
            } else {
                response = deductByHttp(request, operatorPhoneNo);
            }
        } catch (RestClientException | RpcException e) {
            log.error("扣减权益没有得到结果 orderNo={}", orderNo, e);
            throw new BusinessException(ErrorCode.DEDUCT_RESULT_UNKNOWN);
        }

        if (response != null && response.isSuccess()) {
            return;
        }
        String code = response == null ? null : response.getCode();
        for (ErrorCode refusedCode : REFUSED_CODES) {
            if (refusedCode.getCode().equals(code)) {
                throw new BusinessException(refusedCode);
            }
        }
        log.error("扣减权益返回了意外的结果 orderNo={} code={}", orderNo, code);
        throw new BusinessException(ErrorCode.DEDUCT_RESULT_UNKNOWN);
    }

    private ApiResponse<Void> deductByHttp(DeductBenefitRequest request, String operatorPhoneNo) {
        return restClient.post()
                .uri("/api/v1/inner/benefits/deduct")
                .header("X-Pbm-Operator-PhoneNo", operatorPhoneNo)
                .contentType(MediaType.APPLICATION_JSON)
                .body(request)
                .retrieve()
                .body(new ParameterizedTypeReference<ApiResponse<Void>>() {});
    }
}
