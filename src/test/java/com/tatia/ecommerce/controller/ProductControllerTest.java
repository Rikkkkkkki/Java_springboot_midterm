package com.tatia.ecommerce.controller;

import com.tatia.ecommerce.dto.CategoryResponse;
import com.tatia.ecommerce.dto.ProductRequest;
import com.tatia.ecommerce.dto.ProductResponse;
import com.tatia.ecommerce.exception.InvalidFileException;
import com.tatia.ecommerce.exception.ResourceNotFoundException;
import com.tatia.ecommerce.service.ProductService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ProductController.class)
@Import(WebLayerTestConfig.class)
class ProductControllerTest {

    private static final String INVALID_PRODUCT = """
            {"name": "", "price": -5, "stock": -1}
            """;

    private final MockMvc mockMvc;

    @MockitoBean
    private ProductService productService;

    @Autowired
    ProductControllerTest(MockMvc mockMvc) {
        this.mockMvc = mockMvc;
    }

    @Test
    void createReturns401WithJsonErrorWhenNotAuthenticated() throws Exception {
        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Laptop", "price": 1299.99, "stock": 5}
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.error").value("ავტორიზაცია საჭიროა"))
                .andExpect(jsonPath("$.path").value("/api/products"));

        verifyNoInteractions(productService);
    }

    @Test
    @WithMockUser
    void createReturns201WithProduct() throws Exception {
        when(productService.create(any(ProductRequest.class))).thenReturn(sampleProduct(1L, "Laptop", null));

        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Laptop", "description": "Fast", "price": 1299.99, "stock": 5, "categoryIds": [1]}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Laptop"))
                .andExpect(jsonPath("$.categories[0].name").value("Electronics"));
    }

    @Test
    @WithMockUser
    void createReturns400WithEnglishValidationMessages() throws Exception {
        mockMvc.perform(post("/api/products")
                        .header(HttpHeaders.ACCEPT_LANGUAGE, "en")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(INVALID_PRODUCT))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Validation Failed"))
                .andExpect(jsonPath("$.message").value("One or more fields are invalid"))
                .andExpect(jsonPath("$.fieldErrors.name").exists())
                .andExpect(jsonPath("$.fieldErrors.price").value("Price must be greater than 0"))
                .andExpect(jsonPath("$.fieldErrors.stock").value("Stock cannot be negative"));

        verifyNoInteractions(productService);
    }

    @Test
    @WithMockUser
    void createReturns400WithGeorgianValidationMessagesByDefault() throws Exception {
        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(INVALID_PRODUCT))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("ვალიდაციის შეცდომა"))
                .andExpect(jsonPath("$.message").value("ერთი ან მეტი ველი არასწორია"))
                .andExpect(jsonPath("$.fieldErrors.price").value("ფასი უნდა იყოს 0-ზე მეტი"))
                .andExpect(jsonPath("$.fieldErrors.stock").value("მარაგი არ შეიძლება იყოს უარყოფითი"));
    }

    @Test
    @WithMockUser
    void validationMessagesFillInConstraintAttributes() throws Exception {
        mockMvc.perform(post("/api/products")
                        .header(HttpHeaders.ACCEPT_LANGUAGE, "ka")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "A", "price": 10, "stock": 1}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.name").value("პროდუქტის სახელი უნდა შეიცავდეს 2-დან 150-მდე სიმბოლოს"));
    }

    @Test
    void getByIdReturnsProduct() throws Exception {
        when(productService.getById(1L)).thenReturn(sampleProduct(1L, "Laptop", null));

        mockMvc.perform(get("/api/products/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Laptop"))
                .andExpect(jsonPath("$.price").value(1299.99));
    }

    @Test
    void getByIdReturns404InEnglish() throws Exception {
        when(productService.getById(99L)).thenThrow(new ResourceNotFoundException("Product", 99L));

        mockMvc.perform(get("/api/products/99").header(HttpHeaders.ACCEPT_LANGUAGE, "en-US,en;q=0.9"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message").value("Product with id 99 was not found"));
    }

    @Test
    void getByIdReturns404InGeorgian() throws Exception {
        when(productService.getById(12345L)).thenThrow(new ResourceNotFoundException("Product", 12345L));

        mockMvc.perform(get("/api/products/12345").header(HttpHeaders.ACCEPT_LANGUAGE, "ka"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("ვერ მოიძებნა"))
                .andExpect(jsonPath("$.message").value("პროდუქტი ID-ით 12345 ვერ მოიძებნა"));
    }

    @Test
    void unsupportedLanguageFallsBackToGeorgian() throws Exception {
        when(productService.getById(99L)).thenThrow(new ResourceNotFoundException("Product", 99L));

        mockMvc.perform(get("/api/products/99").header(HttpHeaders.ACCEPT_LANGUAGE, "fr"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("პროდუქტი ID-ით 99 ვერ მოიძებნა"));
    }

    @Test
    void getAllPassesPaginationAndSortingToService() throws Exception {
        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        when(productService.getAll(isNull(), isNull(), isNull(), isNull(), pageableCaptor.capture()))
                .thenAnswer(invocation -> new PageImpl<>(
                        List.of(sampleProduct(3L, "Monitor", null)), invocation.getArgument(4), 11));

        mockMvc.perform(get("/api/products").param("page", "1").param("size", "5").param("sort", "price,desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].name").value("Monitor"))
                .andExpect(jsonPath("$.page.number").value(1))
                .andExpect(jsonPath("$.page.size").value(5))
                .andExpect(jsonPath("$.page.totalElements").value(11))
                .andExpect(jsonPath("$.page.totalPages").value(3));

        Pageable pageable = pageableCaptor.getValue();
        assertThat(pageable.getPageNumber()).isEqualTo(1);
        assertThat(pageable.getPageSize()).isEqualTo(5);
        assertThat(pageable.getSort().getOrderFor("price").getDirection()).isEqualTo(Sort.Direction.DESC);
    }

    @Test
    void getAllPassesFiltersToService() throws Exception {
        when(productService.getAll(eq("lap"), eq(2L), eq(new BigDecimal("100")), eq(new BigDecimal("2000")), any()))
                .thenReturn(new PageImpl<>(List.of()));

        mockMvc.perform(get("/api/products")
                        .param("name", "lap")
                        .param("categoryId", "2")
                        .param("minPrice", "100")
                        .param("maxPrice", "2000"))
                .andExpect(status().isOk());

        verify(productService).getAll(eq("lap"), eq(2L), eq(new BigDecimal("100")), eq(new BigDecimal("2000")), any());
    }

    @Test
    void getAllReturnsLocalizedParameterValidationMessage() throws Exception {
        mockMvc.perform(get("/api/products").param("minPrice", "-1").header(HttpHeaders.ACCEPT_LANGUAGE, "en"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.minPrice").value("Price cannot be negative"));
    }

    @Test
    @WithMockUser
    void deleteReturnsLocalizedStatusMessage() throws Exception {
        mockMvc.perform(delete("/api/products/5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("პროდუქტი ID-ით 5 წარმატებით წაიშალა"));

        mockMvc.perform(delete("/api/products/5").header(HttpHeaders.ACCEPT_LANGUAGE, "en"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Product with id 5 was deleted successfully"));
    }

    @Test
    @WithMockUser
    void uploadImageReturnsProductWithImageUrl() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "laptop.png", "image/png", new byte[]{1, 2, 3});
        when(productService.uploadImage(eq(1L), any()))
                .thenReturn(sampleProduct(1L, "Laptop", "products/abc.png"));

        mockMvc.perform(multipart("/api/products/1/image").file(file))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.imagePath").value("products/abc.png"))
                .andExpect(jsonPath("$.imageUrl").value("/uploads/products/abc.png"));
    }

    @Test
    @WithMockUser
    void uploadImageReturns400WhenFileMissing() throws Exception {
        mockMvc.perform(multipart("/api/products/1/image").header(HttpHeaders.ACCEPT_LANGUAGE, "en"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Required file part \"file\" is missing"));
    }

    @Test
    @WithMockUser
    void uploadImageReturns400ForInvalidFile() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "notes.txt", "text/plain", "hi".getBytes());
        when(productService.uploadImage(eq(1L), any()))
                .thenThrow(new InvalidFileException("error.file.unsupportedType", "Unsupported file type", "text/plain"));

        mockMvc.perform(multipart("/api/products/1/image").file(file))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(
                        "ფაილის ტიპი „text/plain“ არ არის მხარდაჭერილი. დასაშვები ტიპები: JPEG, PNG, GIF, WEBP"));
    }

    private static ProductResponse sampleProduct(Long id, String name, String imagePath) {
        String imageUrl = imagePath == null ? null : "/uploads/" + imagePath;
        return new ProductResponse(id, name, "Fast", new BigDecimal("1299.99"), 5, imagePath, imageUrl,
                List.of(new CategoryResponse(1L, "Electronics", null)), LocalDateTime.now(), LocalDateTime.now());
    }
}
