package com.clothesbrand.controller;

import com.clothesbrand.entity.Brand;
import com.clothesbrand.service.BrandService;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/brands")
public class BrandController {

    private final BrandService brandService;

    // Constructor Injection
    public BrandController(BrandService brandService) {
        this.brandService = brandService;
    }

    // Display all brands
    @GetMapping
    public String listBrands(Model model) {
        model.addAttribute("brands", brandService.getAllBrands());
        return "brands";
    }

    // Show Add Brand page
    @GetMapping("/new")
    public String showAddBrandForm(Model model) {
        Brand brand = new Brand();
        model.addAttribute("brand", brand);
        return "add-brand";
    }

    // Save Brand (Supports new creation and update fallback if ID is present)
    @PostMapping("/save")
    public String saveBrand(@ModelAttribute("brand") Brand brand) {
        if (brand.getId() != null) {
            Brand existingBrand = brandService.getBrandById(brand.getId());
            if (existingBrand != null) {
                existingBrand.setBrandName(brand.getBrandName());
                existingBrand.setCountry(brand.getCountry());
                existingBrand.setWebsite(brand.getWebsite());
                existingBrand.setDescription(brand.getDescription());
                existingBrand.setStatus(brand.getStatus());
                brandService.saveBrand(existingBrand);
                return "redirect:/brands";
            }
        }
        brandService.saveBrand(brand);
        return "redirect:/brands";
    }

    // Show Edit Brand page safely
    @GetMapping("/edit/{id}")
    public String showEditBrandForm(@PathVariable Long id, Model model) {
        Brand brand = brandService.getBrandById(id);
        if (brand == null) {
            return "redirect:/brands";
        }
        model.addAttribute("brand", brand);
        return "edit-brand";
    }

    // Update Brand safely by updating fields of existing entity
    @PostMapping("/update/{id}")
    public String updateBrand(
            @PathVariable Long id,
            @ModelAttribute("brand") Brand brand) {

        Brand existingBrand = brandService.getBrandById(id);
        if (existingBrand != null) {
            existingBrand.setBrandName(brand.getBrandName());
            existingBrand.setCountry(brand.getCountry());
            existingBrand.setWebsite(brand.getWebsite());
            existingBrand.setDescription(brand.getDescription());
            existingBrand.setStatus(brand.getStatus());
            brandService.saveBrand(existingBrand);
        } else {
            brand.setId(id);
            brandService.saveBrand(brand);
        }

        return "redirect:/brands";
    }

    // Delete Brand
    @GetMapping("/delete/{id}")
    public String deleteBrand(@PathVariable Long id) {
        brandService.deleteBrand(id);
        return "redirect:/brands";
    }
}
