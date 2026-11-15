package com.tatia.ecommerce.service;

import com.tatia.ecommerce.dto.CustomerSpendingResponse;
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
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class OrderService {

    private final OrderRepository orderRepository;
    private final UserRepository userRepository;
    private final ProductRepository productRepository;

    public OrderService(OrderRepository orderRepository, UserRepository userRepository,
                        ProductRepository productRepository) {
        this.orderRepository = orderRepository;
        this.userRepository = userRepository;
        this.productRepository = productRepository;
    }

    /**
     * Places an order in a single transaction. Any exception thrown here (unknown user or product,
     * not enough stock) rolls back every change, including stock reductions.
     */
    @Transactional
    public OrderResponse placeOrder(OrderRequest request) {
        User user = userRepository.findById(request.userId())
                .orElseThrow(() -> new ResourceNotFoundException("User", request.userId()));

        Map<Long, Integer> quantitiesByProductId = mergeQuantities(request.items());
        Map<Long, Product> productsById = loadProductsForUpdate(quantitiesByProductId.keySet());

        // Check every line first so that no stock is touched when any line fails.
        quantitiesByProductId.forEach((productId, quantity) -> {
            Product product = productsById.get(productId);
            if (product.getStock() < quantity) {
                throw new InsufficientStockException(product.getName(), product.getStock(), quantity);
            }
        });

        Order order = new Order();
        order.setUser(user);
        order.setStatus(OrderStatus.PENDING);

        BigDecimal total = BigDecimal.ZERO;
        for (Map.Entry<Long, Integer> entry : quantitiesByProductId.entrySet()) {
            Product product = productsById.get(entry.getKey());
            int quantity = entry.getValue();

            product.setStock(product.getStock() - quantity);
            OrderItem item = new OrderItem(product, quantity, product.getPrice());
            order.addItem(item);
            total = total.add(item.getSubtotal());
        }
        order.setTotalPrice(total);

        return OrderResponse.from(orderRepository.save(order));
    }

    public Page<OrderResponse> getAll(Pageable pageable) {
        return orderRepository.findAll(pageable).map(OrderResponse::from);
    }

    public OrderResponse getById(Long id) {
        return OrderResponse.from(findOrder(id));
    }

    public Page<OrderResponse> getByUser(Long userId, Pageable pageable) {
        if (!userRepository.existsById(userId)) {
            throw new ResourceNotFoundException("User", userId);
        }
        return orderRepository.findByUserId(userId, pageable).map(OrderResponse::from);
    }

    /**
     * Orders move forward PENDING -> PAID -> SHIPPED -> DELIVERED.
     * They can be CANCELLED only before shipping, which returns the items to stock.
     */
    @Transactional
    public OrderResponse updateStatus(Long id, OrderStatus newStatus) {
        Order order = findOrder(id);
        OrderStatus currentStatus = order.getStatus();

        if (currentStatus == newStatus) {
            return OrderResponse.from(order);
        }
        if (currentStatus.isFinal()) {
            throw new InvalidRequestException("Order is already " + currentStatus + " and cannot be changed");
        }
        if (newStatus == OrderStatus.CANCELLED) {
            if (!currentStatus.holdsReturnableStock()) {
                throw new InvalidRequestException("Order that is " + currentStatus + " can no longer be cancelled");
            }
            restoreStock(order);
        } else if (newStatus.ordinal() < currentStatus.ordinal()) {
            throw new InvalidRequestException("Order status cannot go back from " + currentStatus + " to " + newStatus);
        }

        order.setStatus(newStatus);
        return OrderResponse.from(orderRepository.save(order));
    }

    @Transactional
    public void delete(Long id) {
        Order order = findOrder(id);
        if (order.getStatus().holdsReturnableStock()) {
            restoreStock(order);
        }
        orderRepository.delete(order);
    }

    public List<CustomerSpendingResponse> getSpendingPerCustomer() {
        return orderRepository.calculateTotalSpendingPerCustomer(OrderStatus.CANCELLED);
    }

    private Order findOrder(Long id) {
        return orderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Order", id));
    }

    /** Combines repeated lines for the same product, e.g. two lines of 1 become one line of 2. */
    private Map<Long, Integer> mergeQuantities(List<OrderItemRequest> items) {
        Map<Long, Integer> quantities = new LinkedHashMap<>();
        for (OrderItemRequest item : items) {
            quantities.merge(item.productId(), item.quantity(), Integer::sum);
        }
        return quantities;
    }

    private Map<Long, Product> loadProductsForUpdate(Set<Long> productIds) {
        Map<Long, Product> productsById = productRepository.findAllByIdForUpdate(productIds).stream()
                .collect(Collectors.toMap(Product::getId, Function.identity()));
        for (Long productId : productIds) {
            if (!productsById.containsKey(productId)) {
                throw new ResourceNotFoundException("Product", productId);
            }
        }
        return productsById;
    }

    private void restoreStock(Order order) {
        for (OrderItem item : order.getItems()) {
            Product product = item.getProduct();
            product.setStock(product.getStock() + item.getQuantity());
        }
    }
}
