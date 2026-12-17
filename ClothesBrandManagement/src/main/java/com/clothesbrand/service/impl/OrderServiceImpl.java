package com.clothesbrand.service.impl;

import com.clothesbrand.entity.Order;
import com.clothesbrand.repository.OrderRepository;
import com.clothesbrand.service.OrderService;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Service
public class OrderServiceImpl implements OrderService {

    private final OrderRepository orderRepository;

    public OrderServiceImpl(OrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }

    @Override
    public List<Order> getAllOrders() {
        return orderRepository.findAll();
    }

    @Override
    public Order saveOrder(Order order) {
        // Auto-generate tracking number if missing
        if (order.getTrackingNumber() == null || order.getTrackingNumber().trim().isEmpty()) {
            long count = orderRepository.count();
            order.setTrackingNumber("VM-TRK-" + (1001 + count));
        }

        // Auto-populate initial tracking note if missing
        if (order.getTrackingNote() == null || order.getTrackingNote().trim().isEmpty()) {
            String status = order.getStatus() != null ? order.getStatus().toUpperCase() : "PENDING";
            switch (status) {
                case "PENDING" -> order.setTrackingNote("Order placed and awaiting warehouse processing.");
                case "PROCESSING" -> order.setTrackingNote("Order packaged and queued for carrier dispatch.");
                case "SHIPPED" -> order.setTrackingNote("In transit with regional logistics courier.");
                case "DELIVERED" -> order.setTrackingNote("Package successfully delivered to destination.");
                case "CANCELLED" -> order.setTrackingNote("Order cancelled.");
                default -> order.setTrackingNote("Order status updated to " + status);
            }
        }

        return orderRepository.save(order);
    }

    @Override
    public Order getOrderById(Long id) {
        return orderRepository.findById(id).orElse(null);
    }

    @Override
    public void deleteOrder(Long id) {
        orderRepository.deleteById(id);
    }

    @Override
    public List<Order> getOrdersByStatus(String status) {
        return orderRepository.findByStatus(status);
    }

    @Override
    public long countOrders() {
        return orderRepository.count();
    }

    @Override
    public List<Order> searchOrdersByTracking(String trackingQuery) {
        if (trackingQuery == null || trackingQuery.trim().isEmpty()) {
            return Collections.emptyList();
        }

        String trimmed = trackingQuery.trim();
        List<Order> results = new ArrayList<>(orderRepository.findByTrackingNumberContainingIgnoreCase(trimmed));

        // Also support searching by numeric Order id if the admin types just 1 or 1001
        try {
            Long numericId = Long.parseLong(trimmed);
            orderRepository.findById(numericId).ifPresent(order -> {
                if (results.stream().noneMatch(o -> o.getId().equals(order.getId()))) {
                    results.add(order);
                }
            });
        } catch (NumberFormatException ignored) {
            // Not a pure numeric ID
        }

        return results;
    }

    @Override
    public List<Order> getOrdersByUserEmail(String userEmail) {
        if (userEmail == null || userEmail.trim().isEmpty()) {
            return Collections.emptyList();
        }
        return orderRepository.findByUserEmailOrderByIdDesc(userEmail.trim());
    }
}
