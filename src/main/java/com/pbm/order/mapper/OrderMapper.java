package com.pbm.order.mapper;

import com.pbm.order.entity.OrderDO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface OrderMapper {

    int insert(OrderDO order);

    OrderDO selectByOrderNo(@Param("orderNo") String orderNo);

    OrderDO selectByRequestId(@Param("requestId") String requestId);
}
