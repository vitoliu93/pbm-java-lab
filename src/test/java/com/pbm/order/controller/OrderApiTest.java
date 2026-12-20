package com.pbm.order.controller;

import com.jayway.jsonpath.JsonPath;
import com.pbm.order.store.OrderStore;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class OrderApiTest {

    private static final String URL = "/api/v1/orders";
    private static final String OPERATOR_HEADER = "X-Pbm-Operator-PhoneNo";
    private static final String OPERATOR = "13800000000";
    private static final String VALID_BODY = """
            {"memberId":1001,"drugName":"阿达木单抗","quantity":3,"unitPrice":1290.10}
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoSpyBean
    private OrderStore orderStore;

    @Test
    @DisplayName("下单后能查到同一个订单，且不返回操作人手机号")
    void createThenGet() throws Exception {
        String body = mockMvc.perform(post(URL).header(OPERATOR_HEADER, OPERATOR)
                        .contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.code").value("200000"))
                .andReturn().getResponse().getContentAsString();
        String orderNo = JsonPath.read(body, "$.result.orderNo");

        mockMvc.perform(get(URL + "/" + orderNo).header(OPERATOR_HEADER, OPERATOR))
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.result.orderNo").value(orderNo))
                .andExpect(jsonPath("$.result.totalAmount").value(3870.30))
                .andExpect(jsonPath("$.result.operatorPhoneNo").doesNotExist());
    }

    @Test
    @DisplayName("没带操作人：401001")
    void missingOperator() throws Exception {
        mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("401001"));
    }

    @Test
    @DisplayName("数量为 0：400001，并指出字段")
    void invalidQuantity() throws Exception {
        String body = VALID_BODY.replace("\"quantity\":3", "\"quantity\":0");

        mockMvc.perform(post(URL).header(OPERATOR_HEADER, OPERATOR)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(jsonPath("$.code").value("400001"))
                .andExpect(jsonPath("$.subMessage").value(containsString("quantity")));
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
        doThrow(new IllegalStateException("模拟存储失败")).when(orderStore).save(any());

        mockMvc.perform(post(URL).header(OPERATOR_HEADER, OPERATOR)
                        .contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("500000"));
    }
}
