package com.pbm.order.controller;

import com.jayway.jsonpath.JsonPath;
import com.pbm.common.BusinessException;
import com.pbm.common.ErrorCode;
import com.pbm.order.client.MemberClient;
import com.pbm.order.mapper.OrderMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class OrderApiTest {

    private static final String URL = "/api/v1/orders";
    private static final String OPERATOR_HEADER = "X-Pbm-Operator-PhoneNo";
    private static final String OPERATOR = "13800000000";

    @Autowired
    private MockMvc mockMvc;

    @MockitoSpyBean
    private OrderMapper orderMapper;

    @MockitoBean
    private MemberClient memberClient;

    @Test
    @DisplayName("下单后能查到同一个订单，且不返回操作人手机号")
    void createThenGet() throws Exception {
        String body = mockMvc.perform(post(URL).header(OPERATOR_HEADER, OPERATOR)
                        .contentType(MediaType.APPLICATION_JSON).content(validBody()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.code").value("200000"))
                .andReturn().getResponse().getContentAsString();
        String orderNo = JsonPath.read(body, "$.result.orderNo");
        String createdAt = JsonPath.read(body, "$.result.createdAt");

        mockMvc.perform(get(URL + "/" + orderNo).header(OPERATOR_HEADER, OPERATOR))
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.result.orderNo").value(orderNo))
                .andExpect(jsonPath("$.result.status").value("DEDUCTED"))
                .andExpect(jsonPath("$.result.totalAmount").value(3870.30))
                .andExpect(jsonPath("$.result.createdAt").value(createdAt))
                .andExpect(jsonPath("$.result.operatorPhoneNo").doesNotExist());
    }

    @Test
    @DisplayName("没带操作人：401001")
    void missingOperator() throws Exception {
        mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(validBody()))
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("401001"));
    }

    @Test
    @DisplayName("数量为 0：400001，并指出字段")
    void invalidQuantity() throws Exception {
        String body = validBody().replace("\"quantity\":3", "\"quantity\":0");

        mockMvc.perform(post(URL).header(OPERATOR_HEADER, OPERATOR)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(jsonPath("$.code").value("400001"))
                .andExpect(jsonPath("$.subMessage").value(containsString("quantity")));
    }

    @Test
    @DisplayName("药品名超过 128 个字：400001，不会等到写库才报错")
    void drugNameTooLong() throws Exception {
        String body = validBody().replace("阿达木单抗", "药".repeat(129));

        mockMvc.perform(post(URL).header(OPERATOR_HEADER, OPERATOR)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(jsonPath("$.code").value("400001"))
                .andExpect(jsonPath("$.subMessage").value(containsString("drugName")));
    }

    @Test
    @DisplayName("操作人超过 32 个字符：401001")
    void operatorTooLong() throws Exception {
        mockMvc.perform(post(URL).header(OPERATOR_HEADER, "1".repeat(33))
                        .contentType(MediaType.APPLICATION_JSON).content(validBody()))
                .andExpect(jsonPath("$.code").value("401001"));
    }

    @Test
    @DisplayName("数量写成 1.5：400001，不能悄悄变成 1")
    void decimalQuantity() throws Exception {
        String body = validBody().replace("\"quantity\":3", "\"quantity\":1.5");

        mockMvc.perform(post(URL).header(OPERATOR_HEADER, OPERATOR)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(jsonPath("$.code").value("400001"));
    }

    @Test
    @DisplayName("会员 ID 为 0：400001")
    void invalidMemberId() throws Exception {
        String body = validBody().replace("1001", "0");

        mockMvc.perform(post(URL).header(OPERATOR_HEADER, OPERATOR)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(jsonPath("$.code").value("400001"));
    }

    @Test
    @DisplayName("JSON 后面多出内容：400001")
    void trailingContent() throws Exception {
        String body = validBody() + "xyz";

        mockMvc.perform(post(URL).header(OPERATOR_HEADER, OPERATOR)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(jsonPath("$.code").value("400001"));
    }

    @Test
    @DisplayName("JSON 写错：400001")
    void malformedJson() throws Exception {
        mockMvc.perform(post(URL).header(OPERATOR_HEADER, OPERATOR)
                        .contentType(MediaType.APPLICATION_JSON).content("{"))
                .andExpect(jsonPath("$.code").value("400001"));
    }

    @Test
    @DisplayName("订单不存在：404001")
    void orderNotFound() throws Exception {
        mockMvc.perform(get(URL + "/not-exist").header(OPERATOR_HEADER, OPERATOR))
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("404001"));
    }

    @Test
    @DisplayName("存储失败：HTTP 500 和 500000，不能返回成功")
    void storeFailure() throws Exception {
        doThrow(new IllegalStateException("模拟存储失败")).when(orderMapper).insert(any());

        mockMvc.perform(post(URL).header(OPERATOR_HEADER, OPERATOR)
                        .contentType(MediaType.APPLICATION_JSON).content(validBody()))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("500000"));
    }

    @Test
    @DisplayName("没带 requestId：400001")
    void missingRequestId() throws Exception {
        String body = validBody().replace("requestId", "other");

        mockMvc.perform(post(URL).header(OPERATOR_HEADER, OPERATOR)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(jsonPath("$.code").value("400001"))
                .andExpect(jsonPath("$.subMessage").value(containsString("requestId")));
    }

    @Test
    @DisplayName("关单：状态变成 CLOSED，再关一次返回 409002")
    void closeOrder() throws Exception {
        String memberId = String.valueOf(System.nanoTime());
        doThrow(new BusinessException(ErrorCode.DEDUCT_RESULT_UNKNOWN)).when(memberClient).deduct(any(), any(), any(), any());
        mockMvc.perform(post(URL).header(OPERATOR_HEADER, OPERATOR)
                        .contentType(MediaType.APPLICATION_JSON).content(validBody().replace("1001", memberId)))
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("500001"));
        String body = mockMvc.perform(get(URL).header(OPERATOR_HEADER, OPERATOR).param("memberId", memberId))
                .andReturn().getResponse().getContentAsString();
        String closeUrl = URL + "/" + JsonPath.read(body, "$.result.list[0].orderNo") + "/close";

        mockMvc.perform(post(closeUrl).header(OPERATOR_HEADER, OPERATOR)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"会员取消\"}"))
                .andExpect(jsonPath("$.code").value("200000"))
                .andExpect(jsonPath("$.result.status").value("CLOSED"))
                .andExpect(jsonPath("$.result.closeReason").value("会员取消"));
        mockMvc.perform(post(closeUrl).header(OPERATOR_HEADER, OPERATOR)
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(jsonPath("$.code").value("409002"));
    }

    @Test
    @DisplayName("关单：订单不存在返回 404001")
    void closeOrder_notFound() throws Exception {
        mockMvc.perform(post(URL + "/not-exist/close").header(OPERATOR_HEADER, OPERATOR)
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(jsonPath("$.code").value("404001"));
    }

    @Test
    @DisplayName("列表：按会员查询，不返回操作人手机号")
    void queryOrders() throws Exception {
        String memberId = String.valueOf(System.nanoTime());
        for (int i = 0; i < 3; i++) {
            mockMvc.perform(post(URL).header(OPERATOR_HEADER, OPERATOR)
                    .contentType(MediaType.APPLICATION_JSON).content(validBody().replace("1001", memberId)));
        }

        mockMvc.perform(get(URL).header(OPERATOR_HEADER, OPERATOR)
                        .param("memberId", memberId).param("status", "DEDUCTED")
                        .param("pageNo", "2").param("pageSize", "2"))
                .andExpect(jsonPath("$.code").value("200000"))
                .andExpect(jsonPath("$.result.total").value(3))
                .andExpect(jsonPath("$.result.list.length()").value(1))
                .andExpect(jsonPath("$.result.list[0].operatorPhoneNo").doesNotExist());
    }

    @Test
    @DisplayName("列表：每页超过 100 条、状态写错，都返回 400001")
    void queryOrders_invalidParams() throws Exception {
        mockMvc.perform(get(URL).header(OPERATOR_HEADER, OPERATOR).param("pageSize", "101"))
                .andExpect(jsonPath("$.code").value("400001"));
        mockMvc.perform(get(URL).header(OPERATOR_HEADER, OPERATOR).param("status", "ABC"))
                .andExpect(jsonPath("$.code").value("400001"))
                .andExpect(jsonPath("$.subMessage").value("status格式不对"));
    }

    private static String validBody() {
        return """
                {"requestId":"%s","memberId":1001,"drugName":"阿达木单抗","quantity":3,"unitPrice":1290.10}
                """.formatted(UUID.randomUUID());
    }
}
