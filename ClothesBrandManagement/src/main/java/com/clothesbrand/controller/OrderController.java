package com.clothesbrand.controller;

import com.clothesbrand.entity.Order;
import com.clothesbrand.entity.Product;
import com.clothesbrand.entity.User;
import com.clothesbrand.repository.ProductRepository;
import com.clothesbrand.repository.UserRepository;
import com.clothesbrand.service.OrderService;
import com.clothesbrand.service.ProductService;
import com.clothesbrand.service.UserService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.*;

import java.beans.PropertyEditorSupport;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

@Controller
@RequestMapping("/orders")
public class OrderController {

    private final OrderService orderService;
    private final ProductService productService;
    private final UserService userService;
    private final UserRepository userRepository;
    private final ProductRepository productRepository;

    public OrderController(OrderService orderService,
                           ProductService productService,
                           UserService userService,
                           UserRepository userRepository,
                           ProductRepository productRepository) {
        this.orderService = orderService;
        this.productService = productService;
        this.userService = userService;
        this.userRepository = userRepository;
        this.productRepository = productRepository;
    }

    @InitBinder
    public void initBinder(WebDataBinder binder) {
        PropertyEditorSupport priceEditor = new PropertyEditorSupport() {
            @Override
            public void setAsText(String text) {
                if (text == null || text.isBlank()) {
                    setValue(0.0);
                } else {
                    String clean = text.replace("₹", "").replace("$", "").replace(",", "").trim();
                    try {
                        setValue(Double.parseDouble(clean));
                    } catch (NumberFormatException e) {
                        setValue(0.0);
                    }
                }
            }
        };
        binder.registerCustomEditor(double.class, "price", priceEditor);
        binder.registerCustomEditor(Double.class, "price", priceEditor);
    }

    // Display orders (ROLE_ADMIN uses Tracking ID search box; ROLE_USER sees only their own placed orders)
    @GetMapping
    public String listOrders(@RequestParam(value = "trackingQuery", required = false) String trackingQuery,
                             Authentication authentication,
                             Model model) {
        boolean isAdmin = authentication != null && authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));

        if (isAdmin) {
            boolean hasSearched = (trackingQuery != null && !trackingQuery.trim().isEmpty());
            model.addAttribute("hasSearched", hasSearched);
            model.addAttribute("trackingQuery", trackingQuery != null ? trackingQuery.trim() : "");

            if (hasSearched) {
                List<Order> matchedOrders = orderService.searchOrdersByTracking(trackingQuery);
                model.addAttribute("orders", matchedOrders);
                if (matchedOrders.isEmpty()) {
                    model.addAttribute("searchMessage", "No order found matching Tracking ID '" + trackingQuery.trim() + "'.");
                }
            } else {
                model.addAttribute("orders", Collections.emptyList());
            }
        } else {
            // ROLE_USER: show strictly only the orders placed by this customer account
            String userEmail = (authentication != null) ? authentication.getName() : "";
            model.addAttribute("orders", orderService.getOrdersByUserEmail(userEmail));
            model.addAttribute("hasSearched", false);
            model.addAttribute("trackingQuery", "");
        }

        return "orders";
    }

    // Show Add Order page (Strictly ROLE_USER - Admins cannot place orders)
    @GetMapping("/new")
    public String showAddOrderForm(@RequestParam(value = "productName", required = false) String productNameParam,
                                   @RequestParam(value = "product", required = false) String productParam,
                                   Authentication authentication,
                                   Model model) {
        // Enforce ROLE_USER: if Admin attempts to access, redirect away
        if (authentication != null && authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"))) {
            return "redirect:/orders";
        }

        String targetProduct = (productNameParam != null && !productNameParam.isBlank())
                ? productNameParam
                : productParam;

        Order order = new Order();
        if (targetProduct != null && !targetProduct.isBlank()) {
            order.setProductName(targetProduct);
            productService.getAllProducts().stream()
                .filter(p -> p.getProductName().equalsIgnoreCase(targetProduct))
                .findFirst()
                .ifPresent(p -> {
                    order.setPrice(p.getPrice());
                    order.setQuantity(1);
                });
        }

        // Look up logged-in user to stamp userEmail and pre-populate profile name and address
        if (authentication != null) {
            String authName = authentication.getName();
            order.setUserEmail(authName);

            Optional<User> userOpt = userRepository.findByEmail(authName);
            if (userOpt.isEmpty()) {
                userOpt = userRepository.findAll().stream()
                        .filter(u -> u.getName() != null && u.getName().equalsIgnoreCase(authName))
                        .findFirst();
            }

            if (userOpt.isPresent()) {
                User u = userOpt.get();
                order.setCustomerName(u.getName() != null ? u.getName() : authName);
                if (u.getPhone() != null && !u.getPhone().isBlank()) {
                    order.setPhoneNumber(u.getPhone());
                }
                if (u.getAddress() != null && !u.getAddress().isBlank()) {
                    order.setDeliveryAddress(u.getAddress());
                }
            } else {
                order.setCustomerName(authName);
            }
        }
        order.setStatus("PENDING");

        model.addAttribute("order", order);
        model.addAttribute("products", productService.getAllProducts());
        model.addAttribute("users", userService.getAllUsers());
        return "add-order";
    }

    // Save Order (Strictly ROLE_USER)
    @PostMapping("/save")
    public String saveOrder(@ModelAttribute("order") Order order, Authentication authentication) {
        // Enforce ROLE_USER: if Admin attempts to access, redirect away
        if (authentication != null && authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"))) {
            return "redirect:/orders";
        }

        // Server-side enforcement of userEmail: ensure customer cannot spoof another user's email
        if (authentication != null) {
            order.setUserEmail(authentication.getName());
        }

        // Server-side enforcement of price: recalculate price from product database catalog
        int quantity = order.getQuantity() > 0 ? order.getQuantity() : 1;
        order.setQuantity(quantity);
        if (order.getProductName() != null && !order.getProductName().isBlank()) {
            Optional<Product> prodOpt = productRepository.findFirstByProductNameIgnoreCase(order.getProductName().trim());
            if (prodOpt.isEmpty()) {
                prodOpt = productService.getAllProducts().stream()
                        .filter(p -> p.getProductName() != null && p.getProductName().trim().equalsIgnoreCase(order.getProductName().trim()))
                        .findFirst();
            }
            prodOpt.ifPresent(p -> order.setPrice(p.getPrice() * quantity));
        }

        if (order.getStatus() == null || order.getStatus().isBlank()) {
            order.setStatus("PENDING");
        }
        orderService.saveOrder(order);
        return "redirect:/orders";
    }

    // Show Edit Order page (Strictly ROLE_ADMIN)
    @GetMapping("/edit/{id}")
    public String showEditOrderForm(@PathVariable Long id, Authentication authentication, Model model) {
        if (authentication != null && authentication.getAuthorities().stream()
                .noneMatch(a -> a.getAuthority().equals("ROLE_ADMIN"))) {
            return "redirect:/orders";
        }

        Order order = orderService.getOrderById(id);
        model.addAttribute("order", order);
        model.addAttribute("products", productService.getAllProducts());
        model.addAttribute("users", userService.getAllUsers());
        return "edit-order";
    }

    // Update Order (Strictly ROLE_ADMIN)
    @PostMapping("/update/{id}")
    public String updateOrder(@PathVariable Long id, @ModelAttribute("order") Order order, Authentication authentication) {
        if (authentication != null && authentication.getAuthorities().stream()
                .noneMatch(a -> a.getAuthority().equals("ROLE_ADMIN"))) {
            return "redirect:/orders";
        }

        Order existing = orderService.getOrderById(id);
        if (existing != null) {
            existing.setCustomerName(order.getCustomerName());
            existing.setProductName(order.getProductName());
            existing.setQuantity(order.getQuantity());
            existing.setPrice(order.getPrice());
            existing.setPhoneNumber(order.getPhoneNumber());
            existing.setDeliveryAddress(order.getDeliveryAddress());
            existing.setStatus(order.getStatus());
            existing.setTrackingNumber(order.getTrackingNumber());
            existing.setTrackingNote(order.getTrackingNote());
            if (order.getOrderDate() != null && !order.getOrderDate().isBlank()) {
                existing.setOrderDate(order.getOrderDate());
            }
            if (order.getUserEmail() != null && !order.getUserEmail().isBlank()) {
                existing.setUserEmail(order.getUserEmail());
            }
            orderService.saveOrder(existing);
        } else {
            order.setId(id);
            orderService.saveOrder(order);
        }
        return "redirect:/orders";
    }

    // Delete Order (Strictly ROLE_ADMIN)
    @GetMapping("/delete/{id}")
    public String deleteOrder(@PathVariable Long id, Authentication authentication) {
        if (authentication != null && authentication.getAuthorities().stream()
                .noneMatch(a -> a.getAuthority().equals("ROLE_ADMIN"))) {
            return "redirect:/orders";
        }

        orderService.deleteOrder(id);
        return "redirect:/orders";
    }

    // Cancel Order (Strictly ROLE_ADMIN)
    @GetMapping("/cancel/{id}")
    public String cancelOrder(@PathVariable Long id, Authentication authentication) {
        if (authentication != null && authentication.getAuthorities().stream()
                .noneMatch(a -> a.getAuthority().equals("ROLE_ADMIN"))) {
            return "redirect:/orders";
        }

        Order order = orderService.getOrderById(id);
        if (order != null) {
            order.setStatus("CANCELLED");
            order.setTrackingNote("Order cancelled by store administrator.");
            orderService.saveOrder(order);
        }
        return "redirect:/orders";
    }
}
