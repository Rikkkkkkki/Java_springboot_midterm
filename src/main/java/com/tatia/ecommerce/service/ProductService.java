package com.tatia.ecommerce.service;

import com.tatia.ecommerce.dto.ProductRequest;
import com.tatia.ecommerce.dto.ProductResponse;
import com.tatia.ecommerce.entity.Category;
import com.tatia.ecommerce.entity.Product;
import com.tatia.ecommerce.exception.InvalidRequestException;
import com.tatia.ecommerce.exception.ResourceInUseException;
import com.tatia.ecommerce.exception.ResourceNotFoundException;
import com.tatia.ecommerce.repository.CategoryRepository;
import com.tatia.ecommerce.repository.ProductRepository;
import com.tatia.ecommerce.repository.ProductSpecifications;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Slf4j
@Service
@Transactional(readOnly = true)
public class ProductService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final FileStorageService fileStorageService;

    public ProductService(ProductRepository productRepository, CategoryRepository categoryRepository,
                          FileStorageService fileStorageService) {
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
        this.fileStorageService = fileStorageService;
    }

    @Transactional
    public ProductResponse create(ProductRequest request) {
        Product product = new Product();
        applyRequest(product, request);
        Product saved = productRepository.save(product);
        log.info("Product created: id={}, name={}, price={}, stock={}",
                saved.getId(), saved.getName(), saved.getPrice(), saved.getStock());
        return ProductResponse.from(saved);
    }

    /** Lists products with optional filters; every filter that is null is simply ignored. */
    public Page<ProductResponse> getAll(String name, Long categoryId, BigDecimal minPrice, BigDecimal maxPrice,
                                        Pageable pageable) {
        log.debug("Listing products: name={}, categoryId={}, minPrice={}, maxPrice={}, {}",
                name, categoryId, minPrice, maxPrice, pageable);
        validatePriceRange(minPrice, maxPrice);
        Specification<Product> filter = Specification.allOf(
                ProductSpecifications.nameContains(name),
                ProductSpecifications.inCategory(categoryId),
                ProductSpecifications.priceAtLeast(minPrice),
                ProductSpecifications.priceAtMost(maxPrice)
        );
        return productRepository.findAll(filter, pageable).map(ProductResponse::from);
    }

    public Page<ProductResponse> searchByName(String name, Pageable pageable) {
        return productRepository.findByNameContainingIgnoreCase(name.trim(), pageable).map(ProductResponse::from);
    }

    public Page<ProductResponse> getByPriceRange(BigDecimal minPrice, BigDecimal maxPrice, Pageable pageable) {
        validatePriceRange(minPrice, maxPrice);
        return productRepository.findByPriceBetween(minPrice, maxPrice, pageable).map(ProductResponse::from);
    }

    public Page<ProductResponse> getByCategoryWithMinimumPrice(Long categoryId, BigDecimal minPrice,
                                                               Pageable pageable) {
        if (!categoryRepository.existsById(categoryId)) {
            throw new ResourceNotFoundException("Category", categoryId);
        }
        return productRepository.findByCategoryWithMinimumPrice(categoryId, minPrice, pageable)
                .map(ProductResponse::from);
    }

    public ProductResponse getById(Long id) {
        log.debug("Fetching product id={}", id);
        return ProductResponse.from(findProduct(id));
    }

    @Transactional
    public ProductResponse update(Long id, ProductRequest request) {
        Product product = findProduct(id);
        applyRequest(product, request);
        Product saved = productRepository.save(product);
        log.info("Product updated: id={}, name={}, price={}, stock={}",
                saved.getId(), saved.getName(), saved.getPrice(), saved.getStock());
        return ProductResponse.from(saved);
    }

    @Transactional
    public void delete(Long id) {
        Product product = findProduct(id);
        if (productRepository.existsByIdAndOrderItemsIsNotEmpty(id)) {
            throw new ResourceInUseException("error.product.inOrders",
                    "Product with id " + id + " appears in orders and cannot be deleted", String.valueOf(id));
        }
        String imagePath = product.getImagePath();
        product.clearCategories();
        productRepository.delete(product);
        fileStorageService.delete(imagePath);
        log.info("Product deleted: id={}, name={}", id, product.getName());
    }

    @Transactional
    public ProductResponse uploadImage(Long id, MultipartFile file) {
        Product product = findProduct(id);
        String oldImagePath = product.getImagePath();

        product.setImagePath(fileStorageService.storeProductImage(file));
        Product saved = productRepository.save(product);

        fileStorageService.delete(oldImagePath);
        log.info("Product image uploaded: productId={}, imagePath={}", id, saved.getImagePath());
        return ProductResponse.from(saved);
    }

    private Product findProduct(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product", id));
    }

    private void applyRequest(Product product, ProductRequest request) {
        product.setName(request.name().trim());
        product.setDescription(request.description());
        product.setPrice(request.price());
        product.setStock(request.stock());

        product.clearCategories();
        for (Category category : findCategories(request.categoryIds())) {
            product.addCategory(category);
        }
    }

    private List<Category> findCategories(Set<Long> categoryIds) {
        if (categoryIds == null || categoryIds.isEmpty()) {
            return List.of();
        }
        List<Category> categories = categoryRepository.findAllById(categoryIds);
        if (categories.size() != categoryIds.size()) {
            Set<Long> missing = new HashSet<>(categoryIds);
            categories.forEach(category -> missing.remove(category.getId()));
            throw new ResourceNotFoundException("Category", missing.iterator().next());
        }
        return categories;
    }

    private void validatePriceRange(BigDecimal minPrice, BigDecimal maxPrice) {
        if (minPrice != null && maxPrice != null && minPrice.compareTo(maxPrice) > 0) {
            throw new InvalidRequestException("error.product.invalidPriceRange",
                    "minPrice cannot be greater than maxPrice");
        }
    }
}
