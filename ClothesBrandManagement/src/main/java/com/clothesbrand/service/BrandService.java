package com.clothesbrand.service;

import com.clothesbrand.entity.Brand;

import java.util.List;

public interface BrandService {
    List<Brand> getAllBrands();
    Brand saveBrand(Brand brand);
    Brand getBrandById(Long id);
    Brand updateBrand(Long id, Brand brand);
    void deleteBrand(Long id);
    long countBrands();
}
