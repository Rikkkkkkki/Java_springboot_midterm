package com.tatia.ecommerce.controller;

import com.tatia.ecommerce.config.SecurityConfig;
import com.tatia.ecommerce.dto.OrderItemResponse;
import com.tatia.ecommerce.dto.OrderRequest;
import com.tatia.ecommerce.dto.OrderResponse;
import com.tatia.ecommerce.entity.OrderStatus;
import com.tatia.ecommerce.exception.InsufficientStockException;
import com.tatia.ecommerce.security.SecurityErrorHandler;
import com.tatia.ecommerce.service.OrderService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(OrderController.class)
@Import({SecurityConfig.class, SecurityErrorHandler.class})
@WithMockUser
class OrderControllerTest {

    private final MockMvc mockMvc;

    @MockitoBean
    private OrderService orderService;

    @Autowired
    OrderControllerTest(MockMvc mockMvc) {
        this.mockMvc = mockMvc;
    }

    @Test
    @WithAnonymousUser
    void getAllReturns401WhenNotAuthenticated() throws Exception {
        mockMvc.perform(get("/api/orders"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("Unauthorized"));

        verifyNoInteractions(orderService);
    }

    @Test
    void placeOrderReturns201() throws Exception {
        OrderResponse response = new OrderResponse(1L, LocalDateTime.now(), OrderStatus.PENDING,
                new BigDecimal("20.00"), 1L, "Tatia",
                List.of(new OrderItemResponse(1L, 1L, "Mouse", 2, new BigDecimal("10.00"), new BigDecimal("20.00"))));
        when(orderService.placeOrder(any(OrderRequest.class))).thenReturn(response);

        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"userId": 1, "items": [{"productId": 1, "quantity": 2}]}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.totalPrice").value(20.00))
                .andExpect(jsonPath("$.items[0].productName").value("Mouse"));
    }

    @Test
    void placeOrderReturns409WhenStockIsInsufficient() throws Exception {
        when(orderService.placeOrder(any(OrderRequest.class)))
                .thenThrow(new InsufficientStockException("Mouse", 1, 5));

        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"userId": 1, "items": [{"productId": 1, "quantity": 5}]}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Insufficient stock for product 'Mouse': available 1, requested 5"));
    }

    @Test
    void placeOrderReturns400ForInvalidQuantityAndEmptyUser() throws Exception {
        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"items": [{"productId": 1, "quantity": 0}]}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.userId").value("User id is required"))
                .andExpect(jsonPath("$.fieldErrors['items[0].quantity']").value("Quantity must be at least 1"));

        verifyNoInteractions(orderService);
    }

    @Test
    void placeOrderReturns400WhenItemsAreEmpty() throws Exception {
        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"userId": 1, "items": []}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.items").value("Order must contain at least one item"));
    }
}
