package com.pbm.member.mapper;

import com.pbm.member.entity.MemberCardDO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface MemberCardMapper {

    MemberCardDO selectByMemberId(@Param("memberId") Long memberId);
}
