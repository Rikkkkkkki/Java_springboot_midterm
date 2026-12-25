package com.tatia.ecommerce.service;

import com.tatia.ecommerce.dto.CategoryRequest;
import com.tatia.ecommerce.dto.CategoryResponse;
import com.tatia.ecommerce.entity.Category;
import com.tatia.ecommerce.entity.Product;
import com.tatia.ecommerce.exception.DuplicateResourceException;
import com.tatia.ecommerce.exception.ResourceNotFoundException;
import com.tatia.ecommerce.repository.CategoryRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
@Transactional(readOnly = true)
public class CategoryService {

    private final CategoryRepository categoryRepository;

    public CategoryService(CategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    @Transactional
    public CategoryResponse create(CategoryRequest request) {
        String name = request.name().trim();
        if (categoryRepository.existsByNameIgnoreCase(name)) {
            throw duplicateName(name);
        }
        Category category = new Category();
        category.setName(name);
        category.setDescription(request.description());
        Category saved = categoryRepository.save(category);
        log.info("Category created: id={}, name={}", saved.getId(), saved.getName());
        return CategoryResponse.from(saved);
    }

    public List<CategoryResponse> getAll() {
        log.debug("Listing all categories");
        return categoryRepository.findAll(Sort.by("name")).stream()
                .map(CategoryResponse::from)
                .toList();
    }

    public CategoryResponse getById(Long id) {
        log.debug("Fetching category id={}", id);
        return CategoryResponse.from(findCategory(id));
    }

    @Transactional
    public CategoryResponse update(Long id, CategoryRequest request) {
        Category category = findCategory(id);
        String name = request.name().trim();
        if (categoryRepository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw duplicateName(name);
        }
        category.setName(name);
        category.setDescription(request.description());
        Category saved = categoryRepository.save(category);
        log.info("Category updated: id={}, name={}", saved.getId(), saved.getName());
        return CategoryResponse.from(saved);
    }

    @Transactional
    public void delete(Long id) {
        Category category = findCategory(id);
        // Product owns the join table, so the links must be removed from the product side first.
        List<Product> products = new ArrayList<>(category.getProducts());
        for (Product product : products) {
            product.removeCategory(category);
        }
        categoryRepository.delete(category);
        log.info("Category deleted: id={}, name={}, unlinked products={}", id, category.getName(), products.size());
    }

    private Category findCategory(Long id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category", id));
    }

    private static DuplicateResourceException duplicateName(String name) {
        return new DuplicateResourceException("error.category.nameExists",
                "A category named '" + name + "' already exists", name);
    }
}
