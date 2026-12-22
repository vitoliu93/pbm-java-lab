package com.pbm.member.mapper;

import com.pbm.member.entity.BenefitRecordDO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface BenefitRecordMapper {

    BenefitRecordDO selectByOrderNo(@Param("orderNo") String orderNo);

    int insert(BenefitRecordDO record);
}
