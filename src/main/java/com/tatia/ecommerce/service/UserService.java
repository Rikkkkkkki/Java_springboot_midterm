package com.tatia.ecommerce.service;

import com.tatia.ecommerce.dto.UserRequest;
import com.tatia.ecommerce.dto.UserResponse;
import com.tatia.ecommerce.entity.Role;
import com.tatia.ecommerce.entity.User;
import com.tatia.ecommerce.exception.DuplicateResourceException;
import com.tatia.ecommerce.exception.ResourceInUseException;
import com.tatia.ecommerce.exception.ResourceNotFoundException;
import com.tatia.ecommerce.repository.OrderRepository;
import com.tatia.ecommerce.repository.UserRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@Transactional(readOnly = true)
public class UserService {

    private final UserRepository userRepository;
    private final OrderRepository orderRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, OrderRepository orderRepository,
                       PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.orderRepository = orderRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public UserResponse create(UserRequest request) {
        String email = normalizeEmail(request.email());
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw duplicateEmail(email);
        }
        User user = new User();
        applyRequest(user, request, email);
        User saved = userRepository.save(user);
        log.info("User registered: id={}, email={}, role={}", saved.getId(), saved.getEmail(), saved.getRole());
        return UserResponse.from(saved);
    }

    public Page<UserResponse> getAll(Pageable pageable) {
        log.debug("Listing users: {}", pageable);
        return userRepository.findAll(pageable).map(UserResponse::from);
    }

    public UserResponse getById(Long id) {
        log.debug("Fetching user id={}", id);
        return UserResponse.from(findUser(id));
    }

    public UserResponse getByEmail(String email) {
        return userRepository.findByEmailIgnoreCase(email)
                .map(UserResponse::from)
                .orElseThrow(() -> new ResourceNotFoundException("error.user.emailNotFound",
                        "User with email '" + email + "' was not found", email));
    }

    @Transactional
    public UserResponse update(Long id, UserRequest request) {
        User user = findUser(id);
        String email = normalizeEmail(request.email());
        if (userRepository.existsByEmailIgnoreCaseAndIdNot(email, id)) {
            throw duplicateEmail(email);
        }
        applyRequest(user, request, email);
        User saved = userRepository.save(user);
        log.info("User updated: id={}, email={}, role={}", saved.getId(), saved.getEmail(), saved.getRole());
        return UserResponse.from(saved);
    }

    @Transactional
    public void delete(Long id) {
        User user = findUser(id);
        if (orderRepository.existsByUserId(id)) {
            throw new ResourceInUseException("error.user.hasOrders",
                    "User with id " + id + " has orders and cannot be deleted", String.valueOf(id));
        }
        userRepository.delete(user);
        log.info("User deleted: id={}, email={}", id, user.getEmail());
    }

    private User findUser(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User", id));
    }

    private void applyRequest(User user, UserRequest request, String normalizedEmail) {
        user.setName(request.name().trim());
        user.setEmail(normalizedEmail);
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setRole(request.role() != null ? request.role() : Role.CUSTOMER);
    }

    private static DuplicateResourceException duplicateEmail(String email) {
        return new DuplicateResourceException("error.user.emailExists",
                "A user with email '" + email + "' already exists", email);
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase();
    }
}
