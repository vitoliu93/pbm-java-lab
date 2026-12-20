package com.pbm.order.mapper;

import com.pbm.order.entity.OrderLogDO;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface OrderLogMapper {

    int insert(OrderLogDO orderLog);
}
