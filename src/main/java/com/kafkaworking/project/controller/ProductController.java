package com.kafkaworking.project.controller;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import com.kafkaworking.project.dto.CreateProductRequest;
import com.kafkaworking.project.dto.RestockRequest;
import com.kafkaworking.project.dto.UpdateProductRequest;
import com.kafkaworking.project.entity.Product;
import com.kafkaworking.project.repository.ProductRepository;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/** Anyone can read; changes need MANAGE_PRODUCTS, see SecurityConfig. */
@RestController
@RequestMapping("/api/v1/products")
@RequiredArgsConstructor
public class ProductController {

    private final ProductRepository productRepository;

    @PostMapping("/add")
    @ResponseStatus(HttpStatus.CREATED)
    public Product addProduct(@Valid @RequestBody CreateProductRequest request) {
        checkSale(request.price(), request.salePrice());
        // A null id means this always creates and can never overwrite a product
        return productRepository.save(new Product(null, request.name(), request.description(),
                request.price(), request.stockCount(), request.salePrice()));
    }

    @PutMapping("/{productId}")
    @Transactional
    public void update(@PathVariable Long productId, @Valid @RequestBody UpdateProductRequest request) {
        checkSale(request.price(), request.salePrice());
        found(productRepository.updateDetails(productId, request.name(), request.description(),
                request.price(), request.salePrice()), productId);
    }

    @PostMapping("/{productId}/restock")
    @Transactional
    public void restock(@PathVariable Long productId, @Valid @RequestBody RestockRequest request) {
        found(productRepository.restoreStock(productId, request.quantity()), productId);
    }

    @GetMapping("/all")
    public List<Product> getAllProducts() {
        return productRepository.findAll();
    }

    private static void checkSale(BigDecimal price, BigDecimal salePrice) {
        if (salePrice != null && salePrice.compareTo(price) >= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Sale price must be lower than the price");
        }
    }

    private static void found(int updated, Long productId) {
        if (updated == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found: " + productId);
        }
    }
}
