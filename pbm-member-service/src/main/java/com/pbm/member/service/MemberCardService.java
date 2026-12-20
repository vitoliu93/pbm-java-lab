package com.pbm.member.service;

import com.pbm.common.BusinessException;
import com.pbm.common.ErrorCode;
import com.pbm.member.entity.MemberCardDO;
import com.pbm.member.mapper.MemberCardMapper;
import com.pbm.member.vo.MemberCardVO;
import org.springframework.stereotype.Service;

@Service
public class MemberCardService {

    private final MemberCardMapper memberCardMapper;

    public MemberCardService(MemberCardMapper memberCardMapper) {
        this.memberCardMapper = memberCardMapper;
    }

    public MemberCardVO getCard(Long memberId) {
        MemberCardDO card = memberCardMapper.selectByMemberId(memberId);
        if (card == null) {
            throw new BusinessException(ErrorCode.MEMBER_CARD_NOT_FOUND);
        }
        MemberCardVO vo = new MemberCardVO();
        vo.setCardNo(card.getCardNo());
        vo.setMemberId(card.getMemberId());
        vo.setRemainingCount(card.getRemainingCount());
        vo.setStatus(card.getStatus());
        return vo;
    }
}
