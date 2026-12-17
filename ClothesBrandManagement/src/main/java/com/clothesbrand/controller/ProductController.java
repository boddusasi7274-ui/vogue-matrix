package com.clothesbrand.controller;

import com.clothesbrand.entity.Brand;
import com.clothesbrand.entity.Product;
import com.clothesbrand.repository.ProductRepository;
import com.clothesbrand.service.BrandService;
import com.clothesbrand.service.ProductService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.beans.PropertyEditorSupport;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/products")
public class ProductController {

    private final ProductService productService;
    private final BrandService brandService;
    private final ProductRepository productRepository;

    // Constructor Injection
    public ProductController(ProductService productService,
                             BrandService brandService,
                             ProductRepository productRepository) {
        this.productService = productService;
        this.brandService = brandService;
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

    // Display all products (with optional brand and category filtering)
    @GetMapping
    public String listProducts(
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
        model.addAttribute("categories", productRepository.findDistinctCategories());
        model.addAttribute("brands", getActiveBrands());
        model.addAttribute("selectedCategory", category != null ? category : "ALL");
        model.addAttribute("selectedBrand", brand != null ? brand : "ALL");

        return "products";
    }

    // Show Add Product page
    @GetMapping("/new")
    public String showAddProductForm(Model model) {
        Product product = new Product();
        model.addAttribute("product", product);
        model.addAttribute("brands", getActiveBrands());
        model.addAttribute("categories", productRepository.findDistinctCategories());
        return "add-product";
    }

    // Save Product with optional local file upload or web URL fallback
    @PostMapping("/save")
    public String saveProduct(
            @ModelAttribute("product") Product product,
            @RequestParam(value = "imageFile", required = false) MultipartFile imageFile) {

        handleImageUpload(product, imageFile);
        productService.saveProduct(product);
        return "redirect:/products";
    }

    // Show Edit Product page
    @GetMapping("/edit/{id}")
    public String showEditProductForm(@PathVariable Long id, Model model) {
        Product product = productService.getProductById(id);
        model.addAttribute("product", product);
        model.addAttribute("brands", getActiveBrands());
        model.addAttribute("categories", productRepository.findDistinctCategories());
        return "edit-product";
    }

    // Update Product with optional file upload or preservation of existing image
    @PostMapping("/update/{id}")
    public String updateProduct(
            @PathVariable Long id,
            @ModelAttribute("product") Product product,
            @RequestParam(value = "imageFile", required = false) MultipartFile imageFile) {

        product.setId(id);
        Product existingProduct = productService.getProductById(id);

        if (imageFile != null && !imageFile.isEmpty()) {
            handleImageUpload(product, imageFile);
        } else {
            // If no new file uploaded and URL input was left blank, retain existing image URL
            if ((product.getImageUrl() == null || product.getImageUrl().isBlank()) && existingProduct != null) {
                product.setImageUrl(existingProduct.getImageUrl());
            }
        }

        productService.saveProduct(product);
        return "redirect:/products";
    }

    // Delete Product
    @GetMapping("/delete/{id}")
    public String deleteProduct(@PathVariable Long id) {
        productService.deleteProduct(id);
        return "redirect:/products";
    }

    // Helper: Retrieve all ACTIVE brands (default seeded + dynamically created)
    private List<Brand> getActiveBrands() {
        return brandService.getAllBrands().stream()
                .filter(b -> b.getStatus() == null || "ACTIVE".equalsIgnoreCase(b.getStatus()))
                .collect(Collectors.toList());
    }

    // Helper: Save uploaded MultipartFile to uploads/ with UUID filename
    private void handleImageUpload(Product product, MultipartFile imageFile) {
        if (imageFile != null && !imageFile.isEmpty()) {
            try {
                Path uploadPath = Paths.get("uploads");
                if (!Files.exists(uploadPath)) {
                    Files.createDirectories(uploadPath);
                }

                String originalFilename = imageFile.getOriginalFilename();
                String ext = "";
                if (originalFilename != null && originalFilename.contains(".")) {
                    ext = originalFilename.substring(originalFilename.lastIndexOf("."));
                }
                String cleanBase = (originalFilename != null && originalFilename.contains("."))
                        ? originalFilename.substring(0, originalFilename.lastIndexOf(".")).replaceAll("[^a-zA-Z0-9-_]", "_")
                        : "apparel";

                String filename = UUID.randomUUID().toString() + "_" + cleanBase + ext;
                Path destination = uploadPath.resolve(filename);
                Files.copy(imageFile.getInputStream(), destination, StandardCopyOption.REPLACE_EXISTING);

                product.setImageUrl("/uploads/" + filename);
            } catch (IOException e) {
                System.err.println("Failed to upload image file: " + e.getMessage());
            }
        }
    }
}
