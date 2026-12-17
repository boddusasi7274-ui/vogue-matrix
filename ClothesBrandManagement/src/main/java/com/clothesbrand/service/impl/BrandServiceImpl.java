package com.clothesbrand.service.impl;

import com.clothesbrand.entity.Brand;
import com.clothesbrand.repository.BrandRepository;
import com.clothesbrand.service.BrandService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class BrandServiceImpl implements BrandService {

    private final BrandRepository brandRepository;

    public BrandServiceImpl(BrandRepository brandRepository) {
        this.brandRepository = brandRepository;
    }

    @Override
    public List<Brand> getAllBrands() {
        return brandRepository.findAll();
    }

    @Override
    public Brand saveBrand(Brand brand) {
        return brandRepository.save(brand);
    }

    @Override
    public Brand getBrandById(Long id) {
        return brandRepository.findById(id).orElse(null);
    }

    @Override
    public Brand updateBrand(Long id, Brand brand) {
        Brand existing = getBrandById(id);
        if (existing != null) {
            existing.setBrandName(brand.getBrandName());
            existing.setCountry(brand.getCountry());
            existing.setWebsite(brand.getWebsite());
            existing.setDescription(brand.getDescription());
            existing.setStatus(brand.getStatus());
            return brandRepository.save(existing);
        }
        brand.setId(id);
        return brandRepository.save(brand);
    }

    @Override
    public void deleteBrand(Long id) {
        brandRepository.deleteById(id);
    }

    @Override
    public long countBrands() {
        return brandRepository.count();
    }
}
