package com.demo.orderservice.repository;

import com.demo.orderservice.model.Order;
import org.springframework.stereotype.Repository;

import java.util.*;

@Repository
public class OrderRepository {

    private final Map<Long, Order> store = new HashMap<>();
    private long sequence = 1;

    public List<Order> findAll() {
        return new ArrayList<>(store.values());
    }

    public Optional<Order> findById(Long id) {
        return Optional.ofNullable(store.get(id));
    }

    public Order save(Order order) {
        if (order.getId() == null) {
            order.setId(sequence++);
        }
        store.put(order.getId(), order);
        return order;
    }
}
