package com.clothesbrand.config;

import com.clothesbrand.entity.Brand;
import com.clothesbrand.entity.Order;
import com.clothesbrand.entity.Product;
import com.clothesbrand.entity.User;
import com.clothesbrand.repository.BrandRepository;
import com.clothesbrand.repository.OrderRepository;
import com.clothesbrand.repository.ProductRepository;
import com.clothesbrand.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.Arrays;

@Component
public class DataInitializer implements CommandLineRunner {

    private final BrandRepository brandRepository;
    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(BrandRepository brandRepository,
                           ProductRepository productRepository,
                           OrderRepository orderRepository,
                           UserRepository userRepository,
                           PasswordEncoder passwordEncoder) {
        this.brandRepository = brandRepository;
        this.productRepository = productRepository;
        this.orderRepository = orderRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        if (brandRepository.count() == 0) {
            seedBrands();
        }
        if (productRepository.count() == 0) {
            seedProducts();
        } else {
            // Purge any lingering dummy test artifacts that may have been saved to disk prior to test isolation
            productRepository.findAll().stream()
                .filter(p -> p.getProductName() != null && p.getProductName().toLowerCase().contains("test custom bomber jacket"))
                .forEach(productRepository::delete);

            // Migrate any previously seeded USD products to INR retail prices
            productRepository.findAll().stream()
                .filter(p -> p.getPrice() < 1000.0)
                .forEach(p -> {
                    switch (p.getProductName()) {
                        case "Tech Fleece Full-Zip Hoodie" -> p.setPrice(4999.00);
                        case "Dri-FIT Aeroready Performance Tee" -> p.setPrice(1499.00);
                        case "Air Jordan Retro Statement Jacket" -> p.setPrice(7999.00);
                        case "Tailored Wool Blend Blazer" -> p.setPrice(6499.00);
                        case "Relaxed Linen Camp Collar Shirt" -> p.setPrice(2499.00);
                        case "Pleated Wide-Leg Chinos" -> p.setPrice(2999.00);
                        case "Original 501 Straight Fit Jeans" -> p.setPrice(3999.00);
                        case "Vintage Sherpa Trucker Denim Jacket" -> p.setPrice(5499.00);
                        case "Embroidered Monogram Silk Polo" -> p.setPrice(24999.00);
                        case "Originals Adicolor Classics Firebird Jacket" -> p.setPrice(3499.00);
                        default -> p.setPrice(p.getPrice() * 85.0);
                    }
                    productRepository.save(p);
                });
        }
        if (userRepository.count() == 0) {
            seedUsers();
        }
        if (orderRepository.count() == 0) {
            seedOrders();
        } else {
            // Backfill userEmail, phoneNumber and migrate USD prices to INR for existing seeded orders
            orderRepository.findAll().stream()
                .forEach(o -> {
                    boolean changed = false;
                    if (o.getUserEmail() == null || o.getUserEmail().isBlank()) {
                        if ("Elena Rostova".equalsIgnoreCase(o.getCustomerName())) {
                            o.setUserEmail("elena.rostova@example.com");
                        } else {
                            o.setUserEmail("marcus.vance@example.com");
                        }
                        changed = true;
                    }
                    if (o.getPhoneNumber() == null || o.getPhoneNumber().isBlank()) {
                        if ("Elena Rostova".equalsIgnoreCase(o.getCustomerName()) || "elena.rostova@example.com".equalsIgnoreCase(o.getUserEmail())) {
                            o.setPhoneNumber("+1 (555) 567-8901");
                        } else {
                            o.setPhoneNumber("+1 (555) 456-7890");
                        }
                        changed = true;
                    }
                    if (o.getPrice() < 1000.0) {
                        if ("Tech Fleece Full-Zip Hoodie".equalsIgnoreCase(o.getProductName())) {
                            o.setPrice(4999.00 * Math.max(1, o.getQuantity()));
                        } else if ("Tailored Wool Blend Blazer".equalsIgnoreCase(o.getProductName())) {
                            o.setPrice(6499.00 * Math.max(1, o.getQuantity()));
                        } else if ("Original 501 Straight Fit Jeans".equalsIgnoreCase(o.getProductName())) {
                            o.setPrice(3999.00 * Math.max(1, o.getQuantity()));
                        } else if ("Dri-FIT Aeroready Performance Tee".equalsIgnoreCase(o.getProductName())) {
                            o.setPrice(1499.00 * Math.max(1, o.getQuantity()));
                        } else {
                            o.setPrice(o.getPrice() * 85.0);
                        }
                        changed = true;
                    }
                    if (changed) {
                        orderRepository.save(o);
                    }
                });
        }
    }

    private void seedBrands() {
        brandRepository.saveAll(Arrays.asList(
            new Brand("Nike", "Global athletic footwear, apparel, and equipment pioneer empowering athletes worldwide.", "United States", "https://www.nike.com", "ACTIVE"),
            new Brand("Zara", "International fast-fashion trendsetter delivering contemporary designer styles and ready-to-wear collections.", "Spain", "https://www.zara.com", "ACTIVE"),
            new Brand("Gucci", "Iconic Italian haute couture and luxury fashion house renowned for opulent craftsmanship and timeless elegance.", "Italy", "https://www.gucci.com", "ACTIVE"),
            new Brand("Levi's", "Legendary American denim brand that defined modern casual wear and blue jeans since 1873.", "United States", "https://www.levi.com", "ACTIVE"),
            new Brand("Adidas", "World-renowned sportswear powerhouse fusing high performance technology with iconic street style culture.", "Germany", "https://www.adidas.com", "ACTIVE"),
            new Brand("Ralph Lauren", "Quintessential American luxury lifestyle, timeless collegiate prep, and sophisticated formal fashion.", "United States", "https://www.ralphlauren.com", "ACTIVE")
        ));
    }

    private void seedProducts() {
        productRepository.saveAll(Arrays.asList(
            new Product("Tech Fleece Full-Zip Hoodie", "Nike", "Hoodies", "L", "Obsidian Black", 4999.00, 48,
                "https://images.unsplash.com/photo-1556905055-8f358a7a47b2?auto=format&fit=crop&w=600&q=80"),
            new Product("Dri-FIT Aeroready Performance Tee", "Nike", "T-Shirts", "M", "Royal Blue", 1499.00, 95,
                "https://images.unsplash.com/photo-1521572267360-ee0c2909d518?auto=format&fit=crop&w=600&q=80"),
            new Product("Air Jordan Retro Statement Jacket", "Nike", "Jackets", "XL", "University Red", 7999.00, 24,
                "https://images.unsplash.com/photo-1544441893-675973e31985?auto=format&fit=crop&w=600&q=80"),
            new Product("Tailored Wool Blend Blazer", "Zara", "Blazers", "40R", "Charcoal Gray", 6499.00, 18,
                "https://images.unsplash.com/photo-1507679799987-c73779587ccf?auto=format&fit=crop&w=600&q=80"),
            new Product("Relaxed Linen Camp Collar Shirt", "Zara", "Shirts", "M", "Crisp Ivory", 2499.00, 60,
                "https://images.unsplash.com/photo-1596755094514-f87e34085b2c?auto=format&fit=crop&w=600&q=80"),
            new Product("Pleated Wide-Leg Chinos", "Zara", "Pants", "32x32", "Sand Beige", 2999.00, 40,
                "https://images.unsplash.com/photo-1624378439575-d8705ad7ae80?auto=format&fit=crop&w=600&q=80"),
            new Product("Original 501 Straight Fit Jeans", "Levi's", "Jeans", "34x32", "Stonewash Indigo", 3999.00, 75,
                "https://images.unsplash.com/photo-1542272604-787c3835535d?auto=format&fit=crop&w=600&q=80"),
            new Product("Vintage Sherpa Trucker Denim Jacket", "Levi's", "Jackets", "L", "Faded Denim", 5499.00, 32,
                "https://images.unsplash.com/photo-1576995853123-5a10305d93c0?auto=format&fit=crop&w=600&q=80"),
            new Product("Embroidered Monogram Silk Polo", "Gucci", "Polos", "L", "Forest Green", 24999.00, 10,
                "https://images.unsplash.com/photo-1625910513413-7fc2a8d3876e?auto=format&fit=crop&w=600&q=80"),
            new Product("Originals Adicolor Classics Firebird Jacket", "Adidas", "Jackets", "M", "Signature Black", 3499.00, 55,
                "https://images.unsplash.com/photo-1551028719-00167b16eac5?auto=format&fit=crop&w=600&q=80")
        ));
    }

    private void seedUsers() {
        userRepository.saveAll(Arrays.asList(
            new User("Bindu Madhavi", "admin@clothesbrand.com", passwordEncoder.encode("admin123"), "+1 (555) 234-5678", "100 Fashion Way, Suite 500, New York, NY", "ADMIN"),
            new User("Marcus Vance", "marcus.vance@example.com", passwordEncoder.encode("user123"), "+1 (555) 456-7890", "789 Sunset Blvd, Los Angeles, CA", "CUSTOMER"),
            new User("Elena Rostova", "elena.rostova@example.com", passwordEncoder.encode("user123"), "+1 (555) 567-8901", "12 King Street, London, UK", "CUSTOMER")
        ));
    }

    private void seedOrders() {
        Order o1 = new Order("Marcus Vance", "Tech Fleece Full-Zip Hoodie", 2, 9998.00, "2026-09-18", "789 Sunset Blvd, Los Angeles, CA", "DELIVERED", "VM-TRK-1001", "Delivered to recipient mailbox in Los Angeles, CA");
        o1.setUserEmail("marcus.vance@example.com");
        o1.setPhoneNumber("+1 (555) 456-7890");

        Order o2 = new Order("Elena Rostova", "Tailored Wool Blend Blazer", 1, 6499.00, "2026-09-20", "12 King Street, London, UK", "SHIPPED", "VM-TRK-1002", "Departed international distribution sorting center");
        o2.setUserEmail("elena.rostova@example.com");
        o2.setPhoneNumber("+1 (555) 567-8901");

        Order o3 = new Order("Marcus Vance", "Original 501 Straight Fit Jeans", 2, 7998.00, "2026-09-21", "789 Sunset Blvd, Los Angeles, CA", "PROCESSING", "VM-TRK-1003", "Garments packaged and awaiting carrier pickup");
        o3.setUserEmail("marcus.vance@example.com");
        o3.setPhoneNumber("+1 (555) 456-7890");

        Order o4 = new Order("Elena Rostova", "Dri-FIT Aeroready Performance Tee", 3, 4497.00, "2026-09-22", "12 King Street, London, UK", "PENDING", "VM-TRK-1004", "Order confirmed, pending warehouse allocation");
        o4.setUserEmail("elena.rostova@example.com");
        o4.setPhoneNumber("+1 (555) 567-8901");

        orderRepository.saveAll(Arrays.asList(o1, o2, o3, o4));
    }
}
