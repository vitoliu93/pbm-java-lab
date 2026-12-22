package com.pbm.member.mapper;

import com.pbm.member.entity.MemberCardDO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;

@Mapper
public interface MemberCardMapper {

    MemberCardDO selectByMemberId(@Param("memberId") Long memberId);

    MemberCardDO selectByMemberIdForUpdate(@Param("memberId") Long memberId);

    int deduct(@Param("memberId") Long memberId,
               @Param("count") Integer count,
               @Param("updatedAt") LocalDateTime updatedAt);
}
