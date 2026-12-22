package com.pbm.member.service;

import com.pbm.common.BusinessException;
import com.pbm.common.ErrorCode;
import com.pbm.common.dto.DeductBenefitRequest;
import com.pbm.member.entity.BenefitRecordDO;
import com.pbm.member.entity.MemberCardDO;
import com.pbm.member.mapper.BenefitRecordMapper;
import com.pbm.member.mapper.MemberCardMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

@Service
public class BenefitService {

    private final MemberCardMapper memberCardMapper;
    private final BenefitRecordMapper benefitRecordMapper;

    public BenefitService(MemberCardMapper memberCardMapper, BenefitRecordMapper benefitRecordMapper) {
        this.memberCardMapper = memberCardMapper;
        this.benefitRecordMapper = benefitRecordMapper;
    }

    @Transactional(rollbackFor = Exception.class)
    public void deduct(DeductBenefitRequest request) {
        // 先锁住权益卡，同一张卡的扣减排队执行
        MemberCardDO card = memberCardMapper.selectByMemberIdForUpdate(request.getMemberId());
        if (card == null) {
            throw new BusinessException(ErrorCode.MEMBER_CARD_NOT_FOUND);
        }

        BenefitRecordDO existing = benefitRecordMapper.selectByOrderNo(request.getOrderNo());
        if (existing != null) {
            checkSameDeduction(existing, request);
            return;
        }

        LocalDateTime now = LocalDateTime.now().truncatedTo(ChronoUnit.MILLIS);
        int updatedRows = memberCardMapper.deduct(request.getMemberId(), request.getCount(), now);
        if (updatedRows == 0) {
            if ("FROZEN".equals(card.getStatus())) {
                throw new BusinessException(ErrorCode.MEMBER_CARD_FROZEN);
            }
            throw new BusinessException(ErrorCode.BENEFIT_NOT_ENOUGH);
        }

        BenefitRecordDO record = new BenefitRecordDO();
        record.setOrderNo(request.getOrderNo());
        record.setMemberId(request.getMemberId());
        record.setCount(request.getCount());
        record.setCreatedAt(now);
        benefitRecordMapper.insert(record);
    }

    private void checkSameDeduction(BenefitRecordDO existing, DeductBenefitRequest request) {
        boolean same = existing.getMemberId().equals(request.getMemberId())
                && existing.getCount().equals(request.getCount());
        if (!same) {
            throw new BusinessException(ErrorCode.DEDUCT_CONFLICT);
        }
    }
}
