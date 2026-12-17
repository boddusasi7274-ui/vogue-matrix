package com.clothesbrand.service;

import com.clothesbrand.entity.Order;

import java.util.List;

public interface OrderService {
    List<Order> getAllOrders();
    Order saveOrder(Order order);
    Order getOrderById(Long id);
    void deleteOrder(Long id);
    List<Order> getOrdersByStatus(String status);
    long countOrders();
    List<Order> searchOrdersByTracking(String trackingQuery);
    List<Order> getOrdersByUserEmail(String userEmail);
}
