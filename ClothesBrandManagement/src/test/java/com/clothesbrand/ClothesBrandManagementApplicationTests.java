package com.clothesbrand;

import com.clothesbrand.entity.Order;
import com.clothesbrand.repository.OrderRepository;
import com.clothesbrand.repository.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Transactional
class ClothesBrandManagementApplicationTests {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private ProductRepository productRepository;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .webAppContextSetup(context)
                .apply(springSecurity())
                .build();
    }

    @Test
    void unauthenticatedVisitorAccessingRootRendersWelcomeLandingScreen() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Welcome to")))
                .andExpect(content().string(containsString("VogueMatrix")))
                .andExpect(content().string(containsString("Customer Portal")))
                .andExpect(content().string(containsString("/login/customer")))
                .andExpect(content().string(containsString("Admin Terminal")))
                .andExpect(content().string(containsString("/login/admin")));
    }

    @Test
    void loginFallbackPageIsPubliclyAccessible() throws Exception {
        mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("VogueMatrix")))
                .andExpect(content().string(containsString("Customer Portal")))
                .andExpect(content().string(containsString("Admin Terminal")));
    }

    @Test
    void adminLoginRedirectsToAdminDashboard() throws Exception {
        mockMvc.perform(formLogin("/login").user("admin").password("admin123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/"));
    }

    @Test
    void userLoginRedirectsToShopStorefront() throws Exception {
        mockMvc.perform(formLogin("/login").user("user").password("user123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/shop"));
    }

    @Test
    void managerLoginIsRejected() throws Exception {
        mockMvc.perform(formLogin("/login").user("manager").password("manager123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(header().string("Location", containsString("/login?error")));
    }

    @Test
    @WithMockUser(username = "admin", roles = {"ADMIN"})
    void adminCanAccessDashboard() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Dashboard")))
                .andExpect(content().string(containsString("Active Brands")))
                .andExpect(content().string(not(containsString("id=\"nav-shop\""))));
    }

    @Test
    @WithMockUser(username = "user", roles = {"USER"})
    void userAccessingDashboardRedirectsToShop() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/shop"));
    }

    @Test
    @WithMockUser(username = "user", roles = {"USER"})
    void userCanAccessShopStorefront() throws Exception {
        mockMvc.perform(get("/shop"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Featured Apparel Catalog")))
                .andExpect(content().string(containsString("Order Now")));
    }

    @Test
    @WithMockUser(username = "user", roles = {"USER"})
    void userCanAccessOrderPlacement() throws Exception {
        mockMvc.perform(get("/orders/new"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Place New Customer Order")));
    }

    @Test
    @WithMockUser(username = "admin", roles = {"ADMIN"})
    void adminCannotAccessOrderPlacement() throws Exception {
        mockMvc.perform(get("/orders/new"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "user", roles = {"USER"})
    void userCannotAccessOrderEditing() throws Exception {
        mockMvc.perform(get("/orders/edit/1"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "user", roles = {"USER"})
    void userCannotAccessBrandsOrUsers() throws Exception {
        mockMvc.perform(get("/brands"))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/users"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "marcus.vance@example.com", roles = {"USER"})
    void ordersViewContainsTrackingStepper() throws Exception {
        mockMvc.perform(get("/orders"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("VM-TRK-")))
                .andExpect(content().string(containsString("stepper-track")))
                .andExpect(content().string(containsString("Order Placed")))
                .andExpect(content().string(containsString("Processing")))
                .andExpect(content().string(containsString("Shipped")))
                .andExpect(content().string(containsString("Delivered")))
                .andExpect(content().string(not(containsString("id=\"btn-search-tracking\""))));
    }

    @Test
    @WithMockUser(username = "fresh.customer@example.com", roles = {"USER"})
    void customerWithoutOrdersSeesEmptyStateWithBrowseStorefront() throws Exception {
        mockMvc.perform(get("/orders"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("You haven't placed any apparel orders yet.")))
                .andExpect(content().string(containsString("Browse Storefront")))
                .andExpect(content().string(containsString("/shop")))
                .andExpect(content().string(not(containsString("stepper-track"))));
    }

    @Test
    @WithMockUser(username = "marcus.vance@example.com", roles = {"USER"})
    void orderPlacementPrePopulatesCustomerDetailsFromProfile() throws Exception {
        mockMvc.perform(get("/orders/new"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Marcus Vance")))
                .andExpect(content().string(containsString("789 Sunset Blvd, Los Angeles, CA")));
    }

    @Test
    @WithMockUser(username = "admin", roles = {"ADMIN"})
    void adminOrdersViewShowsSearchBoxAndPromptStateInitially() throws Exception {
        mockMvc.perform(get("/orders"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Search Tracking")))
                .andExpect(content().string(containsString("name=\"trackingQuery\"")))
                .andExpect(content().string(containsString("Enter a Tracking ID above (e.g., VM-TRK-1001) to view and manage customer order tracking.")))
                .andExpect(content().string(not(containsString("btn-edit-order-"))))
                .andExpect(content().string(not(containsString("stepper-track"))));
    }

    @Test
    @WithMockUser(username = "admin", roles = {"ADMIN"})
    void adminOrdersViewSearchMatchingTrackingNumber() throws Exception {
        mockMvc.perform(get("/orders").param("trackingQuery", "VM-TRK-1001"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("VM-TRK-1001")))
                .andExpect(content().string(containsString("stepper-track")))
                .andExpect(content().string(containsString("Update Tracking / Edit")))
                .andExpect(content().string(containsString("Cancel Order")));
    }

    @Test
    @WithMockUser(username = "admin", roles = {"ADMIN"})
    void adminOrdersViewSearchNonExistentTrackingNumber() throws Exception {
        mockMvc.perform(get("/orders").param("trackingQuery", "VM-TRK-9999"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Order Not Found")))
                .andExpect(content().string(containsString("No order found matching Tracking ID")))
                .andExpect(content().string(containsString("VM-TRK-9999")))
                .andExpect(content().string(not(containsString("stepper-track"))));
    }

    @Test
    @WithMockUser(username = "admin", roles = {"ADMIN"})
    void adminOrdersViewSearchByNumericOrderId() throws Exception {
        mockMvc.perform(get("/orders").param("trackingQuery", "1"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Order #1")))
                .andExpect(content().string(containsString("stepper-track")));
    }

    @Test
    @WithMockUser(username = "admin", roles = {"ADMIN"})
    void adminCanAccessProductCreationWithDynamicFeatures() throws Exception {
        mockMvc.perform(get("/products/new"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Add New Apparel Item")))
                .andExpect(content().string(containsString("categorySuggestions")))
                .andExpect(content().string(containsString("imageFile")))
                .andExpect(content().string(containsString("+ Add New Brand")));
    }

    @Test
    @WithMockUser(username = "admin", roles = {"ADMIN"})
    void adminCanSaveProductWithUploadedFile() throws Exception {
        MockMultipartFile mockFile = new MockMultipartFile(
                "imageFile",
                "test-hoodie.jpg",
                "image/jpeg",
                "sample-image-bytes".getBytes()
        );

        mockMvc.perform(multipart("/products/save")
                        .file(mockFile)
                        .param("productName", "Test Custom Bomber Jacket")
                        .param("brand", "Nike")
                        .param("category", "Custom Outerwear")
                        .param("size", "L")
                        .param("color", "Dark Graphite")
                        .param("price", "199.99")
                        .param("quantity", "25"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/products"));
    }

    @Test
    void uploadsEndpointIsPubliclyPermittedWithoutAuthentication() throws Exception {
        // Should not redirect to /login; will return 404 since file doesn't exist, proving it's permitted by security
        mockMvc.perform(get("/uploads/sample-nonexistent.jpg"))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(username = "admin", roles = {"ADMIN"})
    void adminCanAccessBrandEditForm() throws Exception {
        mockMvc.perform(get("/brands/edit/1"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Edit Brand Details")))
                .andExpect(content().string(containsString("form-edit-brand")))
                .andExpect(content().string(containsString("/brands/update/1")));
    }

    @Test
    @WithMockUser(username = "admin", roles = {"ADMIN"})
    void adminCanUpdateBrand() throws Exception {
        mockMvc.perform(post("/brands/update/1")
                        .param("id", "1")
                        .param("brandName", "Nike Innovation")
                        .param("country", "United States")
                        .param("website", "https://www.nike.com")
                        .param("description", "Updated athletic footwear and apparel.")
                        .param("status", "ACTIVE"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/brands"));
    }

    @Test
    @WithMockUser(username = "admin", roles = {"ADMIN"})
    void adminAccessingNonExistentBrandEditRedirectsSafely() throws Exception {
        mockMvc.perform(get("/brands/edit/9999"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/brands"));
    }

    @Test
    @WithMockUser(username = "admin", roles = {"ADMIN"})
    void adminCanSaveAndEditBrandWithLongDescriptionUpTo2000Chars() throws Exception {
        String longDescription = "VogueMatrix heritage craftsmanship collection line exploring luxury modern wear. ".repeat(20);

        mockMvc.perform(post("/brands/update/1")
                        .param("id", "1")
                        .param("brandName", "Nike Extended Heritage")
                        .param("country", "United States")
                        .param("website", "https://www.nike.com/global/heritage/story/longer-url-path-test")
                        .param("description", longDescription)
                        .param("status", "ACTIVE"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/brands"));
    }

    @Test
    @WithMockUser(username = "user", roles = {"USER"})
    void userCannotAccessBrandEditOrUpdate() throws Exception {
        mockMvc.perform(get("/brands/edit/1"))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/brands/update/1")
                        .param("brandName", "Hacked Brand"))
                .andExpect(status().isForbidden());
    }

    @Test
    void customerLoginPageRendersProperly() throws Exception {
        mockMvc.perform(get("/login/customer"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Customer Portal")))
                .andExpect(content().string(containsString("Customer Sign In")))
                .andExpect(content().string(containsString("New Customer? Register Here")))
                .andExpect(content().string(containsString("/register")))
                .andExpect(content().string(containsString("Back to Welcome")));
    }

    @Test
    void adminLoginPageRendersProperly() throws Exception {
        mockMvc.perform(get("/login/admin"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Admin Terminal")))
                .andExpect(content().string(containsString("Administrator Sign In")))
                .andExpect(content().string(not(containsString("Register Here"))))
                .andExpect(content().string(containsString("Back to Welcome")));
    }

    @Test
    void loginAlertBannersRenderProperly() throws Exception {
        mockMvc.perform(get("/login/customer").param("error", "true"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Invalid credentials. Please try again.")));

        mockMvc.perform(get("/login/customer").param("registered", "true"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Account created successfully! Please sign in with your credentials.")));

        mockMvc.perform(get("/login/admin").param("error", "true"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Invalid credentials. Access restricted.")));

        mockMvc.perform(get("/").param("logout", "true"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("You have been safely logged out.")));
    }

    @Test
    void registrationPageIsPubliclyAccessible() throws Exception {
        mockMvc.perform(get("/register"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Create Your Account")))
                .andExpect(content().string(containsString("name=\"name\"")))
                .andExpect(content().string(containsString("name=\"email\"")))
                .andExpect(content().string(containsString("name=\"password\"")))
                .andExpect(content().string(containsString("name=\"phone\"")))
                .andExpect(content().string(containsString("name=\"address\"")))
                .andExpect(content().string(containsString("Back to Login")));
    }

    @Test
    void customerCanSelfRegisterAndLogin() throws Exception {
        String testEmail = "charlotte.test." + System.currentTimeMillis() + "@example.com";

        mockMvc.perform(post("/register")
                        .param("name", "Charlotte Dupont")
                        .param("email", testEmail)
                        .param("password", "couture123")
                        .param("phone", "+1 (555) 321-9876")
                        .param("address", "12 Rue de Rivoli, Paris"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login/customer?registered"));

        // Authenticate with the newly registered customer account
        mockMvc.perform(formLogin("/login").user(testEmail).password("couture123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/shop"));
    }

    @Test
    void customerLoginFailureRedirectsToCustomerLoginWithError() throws Exception {
        mockMvc.perform(post("/login")
                        .with(csrf())
                        .param("portal", "customer")
                        .param("username", "wrongcustomer")
                        .param("password", "wrongpass"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login/customer?error"));
    }

    @Test
    void adminLoginFailureRedirectsToAdminLoginWithError() throws Exception {
        mockMvc.perform(post("/login")
                        .with(csrf())
                        .param("portal", "admin")
                        .param("username", "wrongadmin")
                        .param("password", "wrongpass"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login/admin?error"));
    }

    @Test
    void duplicateEmailRegistrationIsRejected() throws Exception {
        mockMvc.perform(post("/register")
                        .param("name", "Duplicate Marcus")
                        .param("email", "marcus.vance@example.com")
                        .param("password", "newpassword123"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("An account with this email address already exists.")));
    }

    @Test
    void customerOrderIsolationEnforcedOnOrderSave() throws Exception {
        String customerEmail = "isolation.test." + System.currentTimeMillis() + "@example.com";

        // Save order as authenticated customer
        mockMvc.perform(post("/orders/save")
                        .with(csrf())
                        .with(user(customerEmail).roles("USER"))
                        .param("productName", "Tech Fleece Full-Zip Hoodie")
                        .param("quantity", "1")
                        .param("price", "125.00")
                        .param("orderDate", "2026-11-17")
                        .param("customerName", "Spoofed Name")
                        .param("deliveryAddress", "999 Private Oasis Way"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/orders"));

        // Customer sees their own order
        mockMvc.perform(get("/orders")
                        .with(user(customerEmail).roles("USER")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("999 Private Oasis Way")));

        // Another customer does NOT see that order
        mockMvc.perform(get("/orders")
                        .with(user("unrelated.customer@example.com").roles("USER")))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("999 Private Oasis Way"))));
    }

    @Test
    void addOrderFormPreFillsUserDataAndLocksPrice() throws Exception {
        mockMvc.perform(get("/orders/new")
                        .with(user("marcus.vance@example.com").roles("USER")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("id=\"customerName\"")))
                .andExpect(content().string(containsString("Marcus Vance")))
                .andExpect(content().string(containsString("id=\"phoneNumber\"")))
                .andExpect(content().string(containsString("+1 (555) 456-7890")))
                .andExpect(content().string(containsString("789 Sunset Blvd, Los Angeles, CA")))
                .andExpect(content().string(containsString("id=\"price\"")))
                .andExpect(content().string(containsString("readonly")));
    }

    @Test
    void orderSaveEnforcesServerSidePriceRecalculationAndStoresPhoneNumber() throws Exception {
        String testUser = "pricecheck." + System.currentTimeMillis() + "@example.com";
        String customPhone = "+1 (555) 888-9999";

        // Attempt to place an order with a manipulated price of ₹1.00 for 2 items of Tech Fleece (₹4,999 each)
        mockMvc.perform(post("/orders/save")
                        .with(csrf())
                        .with(user(testUser).roles("USER"))
                        .param("productName", "Tech Fleece Full-Zip Hoodie")
                        .param("quantity", "2")
                        .param("price", "1.00") // Manipulated price
                        .param("phoneNumber", customPhone)
                        .param("orderDate", "2026-11-17")
                        .param("customerName", "Test Buyer")
                        .param("deliveryAddress", "123 Security Blvd"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/orders"));

        // Verify in database that price was recalculated to 9998.00 (2 * 4999.00) and phone saved
        List<Order> placedOrders = orderRepository.findByUserEmailOrderByIdDesc(testUser);
        assertFalse(placedOrders.isEmpty());
        Order placed = placedOrders.get(0);
        assertEquals(9998.00, placed.getPrice(), 0.001);
        assertEquals(customPhone, placed.getPhoneNumber());
        assertEquals("Test Buyer", placed.getCustomerName());
    }

    @Test
    @WithMockUser(username = "admin", roles = {"ADMIN"})
    void adminCanEditOrderPriceAndPhoneNumber() throws Exception {
        // Create an initial order
        Order order = new Order("Test Admin Edit", "Tailored Wool Blend Blazer", 1, 189.00, "2026-11-17", "500 Admin Ave", "PROCESSING");
        order.setUserEmail("customer.edit.test@example.com");
        order.setPhoneNumber("+1 (555) 111-2222");
        Order saved = orderRepository.save(order);

        // Verify edit form contains editable phone and price
        mockMvc.perform(get("/orders/edit/" + saved.getId()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("id=\"phoneNumber\"")))
                .andExpect(content().string(containsString("id=\"price\"")));

        // Admin updates both price and phone number
        mockMvc.perform(post("/orders/update/" + saved.getId())
                        .with(csrf())
                        .param("id", String.valueOf(saved.getId()))
                        .param("customerName", "Test Admin Edit Updated")
                        .param("productName", "Tailored Wool Blend Blazer")
                        .param("quantity", "2")
                        .param("price", "350.00") // Admin modified price
                        .param("phoneNumber", "+1 (555) 333-4444") // Admin modified phone
                        .param("orderDate", "2026-11-17")
                        .param("deliveryAddress", "500 Admin Ave Suite 2")
                        .param("status", "SHIPPED")
                        .param("trackingNumber", "VM-TRK-7777")
                        .param("trackingNote", "Package in transit"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/orders"));

        Order updated = orderRepository.findById(saved.getId()).orElseThrow();
        assertEquals(350.00, updated.getPrice(), 0.001);
        assertEquals("+1 (555) 333-4444", updated.getPhoneNumber());
        assertEquals("customer.edit.test@example.com", updated.getUserEmail());
        assertEquals("SHIPPED", updated.getStatus());
    }

    @Test
    void ordersPageDisplaysPhoneNumberInBothViews() throws Exception {
        // Customer view shows their phone number
        mockMvc.perform(get("/orders")
                        .with(user("marcus.vance@example.com").roles("USER")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Contact Phone")))
                .andExpect(content().string(containsString("+1 (555) 456-7890")));

        // Admin tracking search view shows the phone number
        mockMvc.perform(get("/orders")
                        .with(user("admin").roles("ADMIN"))
                        .param("trackingQuery", "VM-TRK-1001"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Contact Phone")))
                .andExpect(content().string(containsString("+1 (555) 456-7890")));
    }

    @Test
    @WithMockUser(username = "admin", roles = {"ADMIN"})
    void templatesRenderIndianRupeeSymbolAndInrLabels() throws Exception {
        // Products inventory table has INR header and Rupee symbol
        mockMvc.perform(get("/products"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Price (INR)")))
                .andExpect(content().string(containsString("₹")));

        // Add Product form has INR label
        mockMvc.perform(get("/products/new"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Price (₹ INR)")));

        // Edit Product form has INR label
        mockMvc.perform(get("/products/edit/1"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Price (₹ INR)")));

        // Storefront / Shop has Price (INR) and Rupee symbol
        mockMvc.perform(get("/shop").with(user("user").roles("USER")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Price (INR)")))
                .andExpect(content().string(containsString("₹")));

        // Add Order form has Total Price (₹ INR)
        mockMvc.perform(get("/orders/new").with(user("user").roles("USER")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Total Price (₹ INR)")))
                .andExpect(content().string(containsString("₹")));

        // Edit Order form has Total Price (₹ INR)
        mockMvc.perform(get("/orders/edit/1"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Total Price (₹ INR)")));

        // Admin Dashboard has Total (INR) and Rupee symbol
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Total (INR)")))
                .andExpect(content().string(containsString("₹")));
    }

    @Test
    @WithMockUser(username = "admin", roles = {"ADMIN"})
    void categoryDropdownFilterOnInventoryAndFreeTextCategoryOnForms() throws Exception {
        // GET /products renders category filter select and brand filter select
        mockMvc.perform(get("/products"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("id=\"categoryFilterSelect\"")))
                .andExpect(content().string(containsString("id=\"brandFilterSelect\"")));

        // GET /shop renders category filter select and brand select
        mockMvc.perform(get("/shop").with(user("customer").roles("USER")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("id=\"shopCategorySelect\"")))
                .andExpect(content().string(containsString("id=\"brandSelect\"")));

        // GET /products/new renders text input with categorySuggestions datalist (undone select)
        mockMvc.perform(get("/products/new"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("id=\"category\"")))
                .andExpect(content().string(containsString("list=\"categorySuggestions\"")))
                .andExpect(content().string(not(containsString("id=\"categorySelect\""))));

        // GET /products/edit/{id} renders text input with categorySuggestions datalist (undone select)
        mockMvc.perform(get("/products/edit/1"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("id=\"category\"")))
                .andExpect(content().string(containsString("list=\"categorySuggestions\"")))
                .andExpect(content().string(not(containsString("id=\"categorySelect\""))));
    }

    @Test
    void portalIsolationEnforcesRolePortalMatching() throws Exception {
        // 1. Admin credentials attempted on Customer Portal -> redirected to /login/customer?portalError
        mockMvc.perform(post("/login")
                        .with(csrf())
                        .param("username", "admin")
                        .param("password", "admin123")
                        .param("loginPortal", "CUSTOMER"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login/customer?portalError"));

        // 2. Customer credentials attempted on Admin Terminal -> redirected to /login/admin?portalError
        mockMvc.perform(post("/login")
                        .with(csrf())
                        .param("username", "user")
                        .param("password", "user123")
                        .param("loginPortal", "ADMIN"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login/admin?portalError"));

        // 3. Admin credentials on Admin Terminal -> successfully redirects to /
        mockMvc.perform(post("/login")
                        .with(csrf())
                        .param("username", "admin")
                        .param("password", "admin123")
                        .param("loginPortal", "ADMIN"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/"));

        // 4. Customer credentials on Customer Portal -> successfully redirects to /shop
        mockMvc.perform(post("/login")
                        .with(csrf())
                        .param("username", "user")
                        .param("password", "user123")
                        .param("loginPortal", "CUSTOMER"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/shop"));

        // 5. Bad password on Customer Portal -> redirects to /login/customer?error
        mockMvc.perform(post("/login")
                        .with(csrf())
                        .param("username", "user")
                        .param("password", "wrongpass")
                        .param("loginPortal", "CUSTOMER"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login/customer?error"));

        // 6. Bad password on Admin Terminal -> redirects to /login/admin?error
        mockMvc.perform(post("/login")
                        .with(csrf())
                        .param("username", "admin")
                        .param("password", "wrongpass")
                        .param("loginPortal", "ADMIN"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login/admin?error"));
    }

    @Test
    void portalLoginTemplatesRenderPortalMarkersAndErrorBanners() throws Exception {
        // Customer login view renders hidden loginPortal=CUSTOMER and alert banner on ?portalError
        mockMvc.perform(get("/login/customer").param("portalError", ""))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("name=\"loginPortal\" value=\"CUSTOMER\"")))
                .andExpect(content().string(containsString("Access Denied: Administrator credentials cannot be used in the Customer Portal.")));

        // Admin login view renders hidden loginPortal=ADMIN and alert banner on ?portalError
        mockMvc.perform(get("/login/admin").param("portalError", ""))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("name=\"loginPortal\" value=\"ADMIN\"")))
                .andExpect(content().string(containsString("Access Denied: Customer credentials are not authorized for the Admin Terminal.")));
    }
}
