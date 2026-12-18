package com.pbm.order.store;

import com.pbm.order.entity.OrderDO;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class OrderStore {

    private final Map<String, OrderDO> orders = new ConcurrentHashMap<>();

    public void save(OrderDO order) {
        orders.put(order.getOrderNo(), order);
    }

    public OrderDO findByOrderNo(String orderNo) {
        return orders.get(orderNo);
    }
}
