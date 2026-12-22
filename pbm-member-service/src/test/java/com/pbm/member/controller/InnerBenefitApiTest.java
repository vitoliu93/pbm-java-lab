package com.pbm.member.controller;

import com.pbm.common.BusinessException;
import com.pbm.common.ErrorCode;
import com.pbm.common.dto.DeductBenefitRequest;
import com.pbm.member.mapper.BenefitRecordMapper;
import com.pbm.member.service.BenefitService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class InnerBenefitApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private BenefitService benefitService;

    @MockitoSpyBean
    private BenefitRecordMapper benefitRecordMapper;

    @Test
    @DisplayName("扣减成功：次数减少，留下扣减记录")
    void deduct() throws Exception {
        long memberId = insertCard(10, "ACTIVE");
        String orderNo = newOrderNo();

        callDeduct(orderNo, memberId, 3).andExpect(jsonPath("$.code").value("200000"));

        assertThat(selectCard(memberId)).isEqualTo("7 ACTIVE");
        assertThat(benefitRecordMapper.selectByOrderNo(orderNo)).hasNoNullFieldsOrProperties();
    }

    @Test
    @DisplayName("刚好用完：状态变成 USED_UP，再扣返回 409003")
    void deduct_usedUp() throws Exception {
        long memberId = insertCard(3, "ACTIVE");

        callDeduct(newOrderNo(), memberId, 3).andExpect(jsonPath("$.code").value("200000"));
        assertThat(selectCard(memberId)).isEqualTo("0 USED_UP");
        callDeduct(newOrderNo(), memberId, 1).andExpect(jsonPath("$.code").value("409003"));
    }

    @Test
    @DisplayName("次数不够、已冻结、没有权益卡：返回各自的错误码，次数不变")
    void deduct_refused() throws Exception {
        long poor = insertCard(2, "ACTIVE");
        long frozen = insertCard(10, "FROZEN");

        callDeduct(newOrderNo(), poor, 3).andExpect(jsonPath("$.code").value("409003"));
        callDeduct(newOrderNo(), frozen, 3).andExpect(jsonPath("$.code").value("409004"));
        callDeduct(newOrderNo(), System.nanoTime(), 3).andExpect(jsonPath("$.code").value("404002"));

        assertThat(selectCard(poor)).isEqualTo("2 ACTIVE");
        assertThat(selectCard(frozen)).isEqualTo("10 FROZEN");
    }

    @Test
    @DisplayName("同一订单号换了次数：409005，不再扣")
    void deduct_conflict() throws Exception {
        long memberId = insertCard(10, "ACTIVE");
        String orderNo = newOrderNo();

        callDeduct(orderNo, memberId, 3).andExpect(jsonPath("$.code").value("200000"));
        callDeduct(orderNo, memberId, 4).andExpect(jsonPath("$.code").value("409005"));

        assertThat(selectCard(memberId)).isEqualTo("7 ACTIVE");
    }

    @Test
    @DisplayName("次数为 0：400001；没带操作人：401001")
    void deduct_invalidRequest() throws Exception {
        callDeduct(newOrderNo(), 1001L, 0).andExpect(jsonPath("$.code").value("400001"));
        mockMvc.perform(post("/api/v1/inner/benefits/deduct").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(jsonPath("$.code").value("401001"));
    }

    @Test
    @DisplayName("扣减记录写入失败：次数退回原值")
    void deduct_rollsBackWhenRecordFails() {
        long memberId = insertCard(10, "ACTIVE");
        doThrow(new IllegalStateException("模拟写入失败")).when(benefitRecordMapper).insert(any());

        assertThrows(IllegalStateException.class, () -> benefitService.deduct(buildRequest(newOrderNo(), memberId, 3)));

        assertThat(selectCard(memberId)).isEqualTo("10 ACTIVE");
    }

    @Test
    @DisplayName("同一订单号 10 个并发：都成功，只扣一次")
    void deduct_concurrentSameOrder() throws Exception {
        long memberId = insertCard(10, "ACTIVE");
        String orderNo = newOrderNo();
        List<DeductBenefitRequest> requests = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            requests.add(buildRequest(orderNo, memberId, 3));
        }

        assertThat(deductConcurrently(requests)).isEqualTo(10);
        assertThat(selectCard(memberId)).isEqualTo("7 ACTIVE");
    }

    @Test
    @DisplayName("剩 3 次，10 个订单同时各扣 1 次：只有 3 个成功，不会扣成负数")
    void deduct_concurrentDifferentOrders() throws Exception {
        long memberId = insertCard(3, "ACTIVE");
        List<DeductBenefitRequest> requests = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            requests.add(buildRequest(newOrderNo(), memberId, 1));
        }

        assertThat(deductConcurrently(requests)).isEqualTo(3);
        assertThat(selectCard(memberId)).isEqualTo("0 USED_UP");
    }

    private int deductConcurrently(List<DeductBenefitRequest> requests) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(requests.size());
        List<Future<Boolean>> futures = new ArrayList<>();
        for (DeductBenefitRequest request : requests) {
            futures.add(pool.submit(() -> {
                try {
                    benefitService.deduct(request);
                    return true;
                } catch (BusinessException e) {
                    assertThat(e.getErrorCode()).isEqualTo(ErrorCode.BENEFIT_NOT_ENOUGH);
                    return false;
                }
            }));
        }
        int successCount = 0;
        for (Future<Boolean> future : futures) {
            if (future.get()) {
                successCount++;
            }
        }
        pool.shutdown();
        return successCount;
    }

    private ResultActions callDeduct(String orderNo, long memberId, int count) throws Exception {
        return mockMvc.perform(post("/api/v1/inner/benefits/deduct")
                .header("X-Pbm-Operator-PhoneNo", "13800000000")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"orderNo\":\"" + orderNo + "\",\"memberId\":" + memberId + ",\"count\":" + count + "}"));
    }

    private DeductBenefitRequest buildRequest(String orderNo, long memberId, int count) {
        DeductBenefitRequest request = new DeductBenefitRequest();
        request.setOrderNo(orderNo);
        request.setMemberId(memberId);
        request.setCount(count);
        return request;
    }

    private String newOrderNo() {
        return UUID.randomUUID().toString();
    }

    private String selectCard(long memberId) {
        return jdbcTemplate.queryForObject("SELECT CONCAT(remaining_count, ' ', status) FROM t_member_card"
                + " WHERE member_id = ?", String.class, memberId);
    }

    private long insertCard(int remainingCount, String status) {
        long memberId = System.nanoTime();
        jdbcTemplate.update("INSERT INTO t_member_card (card_no, member_id, remaining_count, status, created_at, updated_at)"
                + " VALUES (?, ?, ?, ?, NOW(3), NOW(3))", "CARD-" + memberId, memberId, remainingCount, status);
        return memberId;
    }
}
