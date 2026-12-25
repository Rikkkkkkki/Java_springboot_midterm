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
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.support.DefaultMessageSourceResolvable;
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

@Slf4j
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

        Order saved = orderRepository.save(order);
        log.info("Order placed: id={}, userId={}, items={}, total={}",
                saved.getId(), user.getId(), saved.getItems().size(), saved.getTotalPrice());
        return OrderResponse.from(saved);
    }

    public Page<OrderResponse> getAll(Pageable pageable) {
        log.debug("Listing orders: {}", pageable);
        return orderRepository.findAll(pageable).map(OrderResponse::from);
    }

    public OrderResponse getById(Long id) {
        log.debug("Fetching order id={}", id);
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
            throw new InvalidRequestException("error.order.statusFinal",
                    "Order is already " + currentStatus + " and cannot be changed", statusLabel(currentStatus));
        }
        if (newStatus == OrderStatus.CANCELLED) {
            if (!currentStatus.holdsReturnableStock()) {
                throw new InvalidRequestException("error.order.cannotCancel",
                        "Order that is " + currentStatus + " can no longer be cancelled", statusLabel(currentStatus));
            }
            restoreStock(order);
        } else if (newStatus.ordinal() < currentStatus.ordinal()) {
            throw new InvalidRequestException("error.order.statusBackwards",
                    "Order status cannot go back from " + currentStatus + " to " + newStatus,
                    statusLabel(currentStatus), statusLabel(newStatus));
        }

        order.setStatus(newStatus);
        Order saved = orderRepository.save(order);
        log.info("Order status changed: id={}, {} -> {}", id, currentStatus, newStatus);
        return OrderResponse.from(saved);
    }

    @Transactional
    public void delete(Long id) {
        Order order = findOrder(id);
        boolean stockReturned = order.getStatus().holdsReturnableStock();
        if (stockReturned) {
            restoreStock(order);
        }
        orderRepository.delete(order);
        log.info("Order deleted: id={}, status={}, stockReturned={}", id, order.getStatus(), stockReturned);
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

    private static DefaultMessageSourceResolvable statusLabel(OrderStatus status) {
        return new DefaultMessageSourceResolvable("order.status." + status.name());
    }

    private void restoreStock(Order order) {
        for (OrderItem item : order.getItems()) {
            Product product = item.getProduct();
            product.setStock(product.getStock() + item.getQuantity());
        }
    }
}
