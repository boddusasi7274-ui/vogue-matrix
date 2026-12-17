package com.clothesbrand.service;

import com.clothesbrand.entity.Product;

import java.util.List;

public interface ProductService {
    List<Product> getAllProducts();
    Product saveProduct(Product product);
    Product getProductById(Long id);
    void deleteProduct(Long id);
    List<Product> getProductsByBrand(String brand);
    long countProducts();
    List<String> getAllCategories();
}
