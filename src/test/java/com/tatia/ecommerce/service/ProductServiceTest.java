package com.tatia.ecommerce.service;

import com.tatia.ecommerce.dto.ProductRequest;
import com.tatia.ecommerce.dto.ProductResponse;
import com.tatia.ecommerce.entity.Category;
import com.tatia.ecommerce.entity.Product;
import com.tatia.ecommerce.exception.InvalidRequestException;
import com.tatia.ecommerce.exception.ResourceNotFoundException;
import com.tatia.ecommerce.repository.CategoryRepository;
import com.tatia.ecommerce.repository.ProductRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.mock.web.MockMultipartFile;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private FileStorageService fileStorageService;

    @InjectMocks
    private ProductService productService;

    @Test
    void createSavesProductWithCategories() {
        Category electronics = category(1L, "Electronics");
        when(categoryRepository.findAllById(Set.of(1L))).thenReturn(List.of(electronics));
        when(productRepository.save(any(Product.class))).thenAnswer(invocation -> {
            Product product = invocation.getArgument(0);
            product.setId(10L);
            return product;
        });

        ProductRequest request = new ProductRequest("  Laptop ", "Fast laptop",
                new BigDecimal("1299.99"), 5, Set.of(1L));
        ProductResponse response = productService.create(request);

        assertThat(response.id()).isEqualTo(10L);
        assertThat(response.name()).isEqualTo("Laptop");
        assertThat(response.price()).isEqualByComparingTo("1299.99");
        assertThat(response.stock()).isEqualTo(5);
        assertThat(response.categories()).extracting("name").containsExactly("Electronics");
        assertThat(electronics.getProducts()).hasSize(1);
    }

    @Test
    void createFailsWhenCategoryDoesNotExist() {
        when(categoryRepository.findAllById(Set.of(99L))).thenReturn(List.of());

        ProductRequest request = new ProductRequest("Laptop", null, BigDecimal.TEN, 1, Set.of(99L));

        assertThatThrownBy(() -> productService.create(request))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Category with id 99");
        verify(productRepository, never()).save(any());
    }

    @Test
    void getByIdReturnsProduct() {
        Product product = product(1L, "Mouse", "25.00", 10);
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));

        ProductResponse response = productService.getById(1L);

        assertThat(response.id()).isEqualTo(1L);
        assertThat(response.name()).isEqualTo("Mouse");
    }

    @Test
    void getByIdThrowsWhenProductMissing() {
        when(productRepository.findById(42L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.getById(42L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Product with id 42 was not found");
    }

    @Test
    @SuppressWarnings("unchecked")
    void getAllReturnsRequestedPage() {
        Pageable pageable = PageRequest.of(1, 2, Sort.by(Sort.Direction.DESC, "price"));
        List<Product> pageContent = List.of(product(3L, "Monitor", "300.00", 4), product(4L, "Keyboard", "80.00", 7));
        when(productRepository.findAll(any(Specification.class), eq(pageable)))
                .thenReturn(new PageImpl<>(pageContent, pageable, 6));

        Page<ProductResponse> page = productService.getAll(null, null, null, null, pageable);

        assertThat(page.getNumber()).isEqualTo(1);
        assertThat(page.getSize()).isEqualTo(2);
        assertThat(page.getTotalElements()).isEqualTo(6);
        assertThat(page.getTotalPages()).isEqualTo(3);
        assertThat(page.getContent()).extracting(ProductResponse::name).containsExactly("Monitor", "Keyboard");
    }

    @Test
    void getAllRejectsInvertedPriceRange() {
        Pageable pageable = PageRequest.of(0, 10);

        assertThatThrownBy(() -> productService.getAll(null, null, new BigDecimal("50"), new BigDecimal("10"), pageable))
                .isInstanceOf(InvalidRequestException.class);
    }

    @Test
    void uploadImageStoresFileAndReplacesOldImage() {
        Product product = product(1L, "Mouse", "25.00", 10);
        product.setImagePath("products/old.png");
        MockMultipartFile file = new MockMultipartFile("file", "mouse.png", "image/png", new byte[]{1, 2, 3});

        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(fileStorageService.storeProductImage(file)).thenReturn("products/new.png");
        when(productRepository.save(product)).thenReturn(product);

        ProductResponse response = productService.uploadImage(1L, file);

        assertThat(response.imagePath()).isEqualTo("products/new.png");
        assertThat(response.imageUrl()).isEqualTo("/uploads/products/new.png");
        verify(fileStorageService).delete("products/old.png");
    }

    private static Category category(Long id, String name) {
        Category category = new Category();
        category.setId(id);
        category.setName(name);
        return category;
    }

    private static Product product(Long id, String name, String price, int stock) {
        Product product = new Product();
        product.setId(id);
        product.setName(name);
        product.setPrice(new BigDecimal(price));
        product.setStock(stock);
        return product;
    }
}
