package com.pbm.order.mapper;

import com.pbm.order.entity.OrderDO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface OrderMapper {

    int insert(OrderDO order);

    OrderDO selectByOrderNo(@Param("orderNo") String orderNo);

    OrderDO selectByRequestId(@Param("requestId") String requestId);

    long countByCondition(@Param("memberId") Long memberId, @Param("status") String status);

    List<OrderDO> selectByCondition(@Param("memberId") Long memberId, @Param("status") String status,
                                    @Param("offset") long offset, @Param("limit") int limit);

    int updateSelective(@Param("order") OrderDO order, @Param("fromStatus") String fromStatus);
}
