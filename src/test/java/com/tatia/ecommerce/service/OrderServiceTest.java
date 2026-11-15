package com.tatia.ecommerce.service;

import com.tatia.ecommerce.dto.OrderItemRequest;
import com.tatia.ecommerce.dto.OrderRequest;
import com.tatia.ecommerce.dto.OrderResponse;
import com.tatia.ecommerce.entity.Order;
import com.tatia.ecommerce.entity.OrderItem;
import com.tatia.ecommerce.entity.OrderStatus;
import com.tatia.ecommerce.entity.Product;
import com.tatia.ecommerce.entity.User;
import com.tatia.ecommerce.exception.InsufficientStockException;
import com.tatia.ecommerce.exception.InvalidRequestException;
import com.tatia.ecommerce.exception.ResourceNotFoundException;
import com.tatia.ecommerce.repository.OrderRepository;
import com.tatia.ecommerce.repository.ProductRepository;
import com.tatia.ecommerce.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private ProductRepository productRepository;

    @InjectMocks
    private OrderService orderService;

    @Test
    void placeOrderCalculatesTotalFromDatabasePricesAndReducesStock() {
        User user = user();
        Product mouse = product(1L, "Mouse", "10.00", 5);
        Product cable = product(2L, "Cable", "5.50", 3);

        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(productRepository.findAllByIdForUpdate(anyCollection())).thenReturn(List.of(mouse, cable));
        when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> {
            Order order = invocation.getArgument(0);
            order.setId(100L);
            return order;
        });

        OrderRequest request = new OrderRequest(1L, List.of(
                new OrderItemRequest(1L, 2),
                new OrderItemRequest(2L, 1)
        ));
        OrderResponse response = orderService.placeOrder(request);

        assertThat(response.id()).isEqualTo(100L);
        assertThat(response.status()).isEqualTo(OrderStatus.PENDING);
        assertThat(response.userId()).isEqualTo(1L);
        assertThat(response.totalPrice()).isEqualByComparingTo("25.50");
        assertThat(response.items()).hasSize(2);
        assertThat(response.items().getFirst().unitPrice()).isEqualByComparingTo("10.00");
        assertThat(mouse.getStock()).isEqualTo(3);
        assertThat(cable.getStock()).isEqualTo(2);
    }

    @Test
    void placeOrderMergesRepeatedProductLines() {
        Product mouse = product(1L, "Mouse", "10.00", 5);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user()));
        when(productRepository.findAllByIdForUpdate(anyCollection())).thenReturn(List.of(mouse));
        when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> invocation.getArgument(0));

        OrderRequest request = new OrderRequest(1L, List.of(
                new OrderItemRequest(1L, 1),
                new OrderItemRequest(1L, 2)
        ));
        OrderResponse response = orderService.placeOrder(request);

        assertThat(response.items()).singleElement().satisfies(item -> assertThat(item.quantity()).isEqualTo(3));
        assertThat(response.totalPrice()).isEqualByComparingTo("30.00");
        assertThat(mouse.getStock()).isEqualTo(2);
    }

    @Test
    void placeOrderFailsWhenStockIsInsufficientAndChangesNothing() {
        Product mouse = product(1L, "Mouse", "10.00", 5);
        Product cable = product(2L, "Cable", "5.50", 1);

        when(userRepository.findById(1L)).thenReturn(Optional.of(user()));
        when(productRepository.findAllByIdForUpdate(anyCollection())).thenReturn(List.of(mouse, cable));

        OrderRequest request = new OrderRequest(1L, List.of(
                new OrderItemRequest(1L, 2),
                new OrderItemRequest(2L, 4)
        ));

        assertThatThrownBy(() -> orderService.placeOrder(request))
                .isInstanceOf(InsufficientStockException.class)
                .hasMessageContaining("Cable")
                .hasMessageContaining("available 1, requested 4");
        assertThat(mouse.getStock()).isEqualTo(5);
        assertThat(cable.getStock()).isEqualTo(1);
        verify(orderRepository, never()).save(any());
    }

    @Test
    void placeOrderFailsWhenProductDoesNotExist() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(user()));
        when(productRepository.findAllByIdForUpdate(anyCollection())).thenReturn(List.of());

        OrderRequest request = new OrderRequest(1L, List.of(new OrderItemRequest(7L, 1)));

        assertThatThrownBy(() -> orderService.placeOrder(request))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Product with id 7 was not found");
        verify(orderRepository, never()).save(any());
    }

    @Test
    void cancellingPendingOrderRestoresStock() {
        Product mouse = product(1L, "Mouse", "10.00", 3);
        Order order = order(OrderStatus.PENDING, mouse, 2);
        when(orderRepository.findById(5L)).thenReturn(Optional.of(order));
        when(orderRepository.save(order)).thenReturn(order);

        OrderResponse response = orderService.updateStatus(5L, OrderStatus.CANCELLED);

        assertThat(response.status()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(mouse.getStock()).isEqualTo(5);
    }

    @Test
    void shippedOrderCannotBeCancelled() {
        Product mouse = product(1L, "Mouse", "10.00", 3);
        Order order = order(OrderStatus.SHIPPED, mouse, 2);
        when(orderRepository.findById(5L)).thenReturn(Optional.of(order));

        assertThatThrownBy(() -> orderService.updateStatus(5L, OrderStatus.CANCELLED))
                .isInstanceOf(InvalidRequestException.class);
        assertThat(mouse.getStock()).isEqualTo(3);
    }

    private static User user() {
        User user = new User();
        user.setId(1L);
        user.setName("Tatia");
        user.setEmail("tatia@example.com");
        return user;
    }

    private static Product product(Long id, String name, String price, int stock) {
        Product product = new Product();
        product.setId(id);
        product.setName(name);
        product.setPrice(new BigDecimal(price));
        product.setStock(stock);
        return product;
    }

    private static Order order(OrderStatus status, Product product, int quantity) {
        Order order = new Order();
        order.setId(5L);
        order.setUser(user());
        order.setStatus(status);
        order.addItem(new OrderItem(product, quantity, product.getPrice()));
        order.setTotalPrice(product.getPrice().multiply(BigDecimal.valueOf(quantity)));
        return order;
    }
}
