package com.example.ministock.service;

import com.example.ministock.domain.Product;
import com.example.ministock.domain.User;
import com.example.ministock.repository.ProductRepository;
import com.example.ministock.repository.UserRepository;
import com.example.ministock.security.SecurityUtils;
import java.util.Optional;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

/**
 * Lookups the stock operations share: the product by id (404 when it does not exist) and the user behind the token.
 */
@Component
class StockOperations {

    private final ProductRepository productRepository;
    private final UserRepository userRepository;

    StockOperations(ProductRepository productRepository, UserRepository userRepository) {
        this.productRepository = productRepository;
        this.userRepository = userRepository;
    }

    Product product(Long id) {
        return productRepository.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product " + id + " does not exist."));
    }

    /** The caller, from the token. Empty only for an account that exists in the token but not in the database. */
    Optional<User> currentUser() {
        return SecurityUtils.getCurrentUserLogin().flatMap(userRepository::findOneByLogin);
    }

    User currentUserOrFail() {
        return currentUser().orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "The caller is not a known user."));
    }
}
