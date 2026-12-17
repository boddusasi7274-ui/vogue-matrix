package com.clothesbrand.controller;

import com.clothesbrand.entity.Product;
import com.clothesbrand.entity.User;
import com.clothesbrand.repository.UserRepository;
import com.clothesbrand.service.BrandService;
import com.clothesbrand.service.OrderService;
import com.clothesbrand.service.ProductService;
import com.clothesbrand.service.UserService;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;
import java.util.stream.Collectors;

@Controller
public class HomeController {

    private final BrandService brandService;
    private final ProductService productService;
    private final OrderService orderService;
    private final UserService userService;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public HomeController(BrandService brandService,
                          ProductService productService,
                          OrderService orderService,
                          UserService userService,
                          UserRepository userRepository,
                          PasswordEncoder passwordEncoder) {
        this.brandService = brandService;
        this.productService = productService;
        this.orderService = orderService;
        this.userService = userService;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @GetMapping("/")
    public String home(Authentication authentication, Model model) {
        // Unauthenticated visitors: render the Portal Selection Landing Screen (welcome.html)
        if (authentication == null || !authentication.isAuthenticated()
                || (authentication instanceof AnonymousAuthenticationToken)) {
            return "welcome";
        }

        // Authenticated ROLE_USER: redirect to Customer Storefront (/shop)
        if (authentication.getAuthorities().stream()
                .noneMatch(a -> a.getAuthority().equals("ROLE_ADMIN"))) {
            return "redirect:/shop";
        }

        // Authenticated ROLE_ADMIN: render Admin Executive Dashboard (home.html)
        model.addAttribute("totalBrands", brandService.countBrands());
        model.addAttribute("totalProducts", productService.countProducts());
        model.addAttribute("totalOrders", orderService.countOrders());
        model.addAttribute("totalUsers", userService.countUsers());
        
        model.addAttribute("featuredBrands", brandService.getAllBrands().stream().limit(6).collect(Collectors.toList()));
        model.addAttribute("featuredProducts", productService.getAllProducts().stream().limit(6).collect(Collectors.toList()));
        model.addAttribute("recentOrders", orderService.getAllOrders().stream().limit(5).collect(Collectors.toList()));

        return "home";
    }

    // Customer Storefront Dashboard (with dynamic category & brand filtering)
    @GetMapping("/shop")
    public String shop(
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String brand,
            Model model) {

        List<Product> products = productService.getAllProducts();

        if (category != null && !category.isBlank() && !"ALL".equalsIgnoreCase(category)) {
            products = products.stream()
                    .filter(p -> category.equalsIgnoreCase(p.getCategory()))
                    .collect(Collectors.toList());
        }

        if (brand != null && !brand.isBlank() && !"ALL".equalsIgnoreCase(brand)) {
            products = products.stream()
                    .filter(p -> brand.equalsIgnoreCase(p.getBrand()))
                    .collect(Collectors.toList());
        }

        model.addAttribute("products", products);
        model.addAttribute("brands", brandService.getAllBrands().stream()
                .filter(b -> b.getStatus() == null || "ACTIVE".equalsIgnoreCase(b.getStatus()))
                .collect(Collectors.toList()));
        model.addAttribute("categories", productService.getAllCategories());
        model.addAttribute("selectedCategory", category != null ? category : "ALL");
        model.addAttribute("selectedBrand", brand != null ? brand : "ALL");

        return "user-dashboard";
    }

    @GetMapping("/about")
    public String about(Model model) {
        model.addAttribute("totalBrands", brandService.countBrands());
        model.addAttribute("totalProducts", productService.countProducts());
        return "about";
    }

    @GetMapping("/contact")
    public String contact() {
        return "contact";
    }

    @GetMapping("/login")
    public String login(Authentication authentication) {
        if (authentication != null && authentication.isAuthenticated()
                && !(authentication instanceof AnonymousAuthenticationToken)) {
            boolean isAdmin = authentication.getAuthorities().stream()
                    .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
            return isAdmin ? "redirect:/" : "redirect:/shop";
        }
        return "welcome";
    }

    // Dedicated Customer Login Page
    @GetMapping("/login/customer")
    public String customerLogin(Authentication authentication) {
        if (authentication != null && authentication.isAuthenticated()
                && !(authentication instanceof AnonymousAuthenticationToken)) {
            boolean isAdmin = authentication.getAuthorities().stream()
                    .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
            return isAdmin ? "redirect:/" : "redirect:/shop";
        }
        return "customer-login";
    }

    // Dedicated Administrator Terminal Login Page
    @GetMapping("/login/admin")
    public String adminLogin(Authentication authentication) {
        if (authentication != null && authentication.isAuthenticated()
                && !(authentication instanceof AnonymousAuthenticationToken)) {
            boolean isAdmin = authentication.getAuthorities().stream()
                    .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
            return isAdmin ? "redirect:/" : "redirect:/shop";
        }
        return "admin-login";
    }

    // Customer Registration Form
    @GetMapping("/register")
    public String registerForm(Authentication authentication, Model model) {
        if (authentication != null && authentication.isAuthenticated()
                && !(authentication instanceof AnonymousAuthenticationToken)) {
            boolean isAdmin = authentication.getAuthorities().stream()
                    .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
            return isAdmin ? "redirect:/" : "redirect:/shop";
        }
        model.addAttribute("user", new User());
        return "register";
    }

    // Customer Registration Submission (Self-Registration strictly forces ROLE_USER)
    @PostMapping("/register")
    public String registerUser(@ModelAttribute("user") User user, Model model) {
        if (user.getEmail() == null || user.getEmail().trim().isEmpty()) {
            model.addAttribute("errorMessage", "Email address is required.");
            model.addAttribute("user", user);
            return "register";
        }

        String trimmedEmail = user.getEmail().trim();
        if (userRepository.findByEmail(trimmedEmail).isPresent()
                || "admin".equalsIgnoreCase(trimmedEmail)
                || "user".equalsIgnoreCase(trimmedEmail)) {
            model.addAttribute("errorMessage", "An account with this email address already exists. Please sign in or use another email.");
            model.addAttribute("user", user);
            return "register";
        }

        user.setEmail(trimmedEmail);
        user.setRole("USER");
        user.setPassword(passwordEncoder.encode(user.getPassword()));
        userRepository.save(user);

        return "redirect:/login/customer?registered";
    }
}
