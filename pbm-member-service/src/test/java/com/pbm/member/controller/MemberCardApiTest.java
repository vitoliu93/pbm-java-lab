package com.pbm.member.controller;

import com.pbm.member.entity.MemberCardDO;
import com.pbm.member.mapper.MemberCardMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class MemberCardApiTest {

    private static final String OPERATOR_HEADER = "X-Pbm-Operator-PhoneNo";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private MemberCardMapper memberCardMapper;

    @Test
    @DisplayName("查询权益卡：返回卡号、剩余次数和状态")
    void getCard() throws Exception {
        long memberId = insertCard();

        mockMvc.perform(get("/api/v1/members/" + memberId + "/card").header(OPERATOR_HEADER, "13800000000"))
                .andExpect(jsonPath("$.code").value("200000"))
                .andExpect(jsonPath("$.result.cardNo").value("CARD-" + memberId))
                .andExpect(jsonPath("$.result.memberId").value(memberId))
                .andExpect(jsonPath("$.result.remainingCount").value(10))
                .andExpect(jsonPath("$.result.status").value("ACTIVE"));
    }

    @Test
    @DisplayName("Mapper：每一列都能读出来")
    void selectByMemberId_mapsAllColumns() {
        MemberCardDO card = memberCardMapper.selectByMemberId(insertCard());

        assertThat(card).hasNoNullFieldsOrProperties();
    }

    @Test
    @DisplayName("权益卡不存在：404002")
    void cardNotFound() throws Exception {
        mockMvc.perform(get("/api/v1/members/-1/card").header(OPERATOR_HEADER, "13800000000"))
                .andExpect(jsonPath("$.code").value("404002"));
    }

    @Test
    @DisplayName("会员 ID 不是数字：400001")
    void invalidMemberId() throws Exception {
        mockMvc.perform(get("/api/v1/members/abc/card").header(OPERATOR_HEADER, "13800000000"))
                .andExpect(jsonPath("$.code").value("400001"));
    }

    @Test
    @DisplayName("没带操作人：401001")
    void missingOperator() throws Exception {
        mockMvc.perform(get("/api/v1/members/1001/card"))
                .andExpect(jsonPath("$.code").value("401001"));
    }

    private long insertCard() {
        long memberId = System.nanoTime();
        jdbcTemplate.update("INSERT INTO t_member_card (card_no, member_id, remaining_count, status, created_at, updated_at)"
                + " VALUES (?, ?, 10, 'ACTIVE', NOW(3), NOW(3))", "CARD-" + memberId, memberId);
        return memberId;
    }
}
