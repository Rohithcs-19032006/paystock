package com.paystock.order.service;

import com.paystock.order.dto.ProductCreateRequest;
import com.paystock.order.dto.ProductResponse;
import com.paystock.order.dto.StockUpdateRequest;
import com.paystock.order.exception.ApplicationException;
import com.paystock.order.exception.OrderNotFoundException;
import com.paystock.order.model.Product;
import com.paystock.order.repository.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ProductService {

    private final ProductRepository productRepository;

    public ProductService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @Transactional
    public ProductResponse createProduct(ProductCreateRequest request) {
        Product product = new Product(request.name(), request.description(), request.price(), request.stock());
        Product saved = productRepository.save(product);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public ProductResponse getProduct(Long id) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ApplicationException("PRODUCT_NOT_FOUND", "Product not found: " + id));
        return toResponse(product);
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> listProducts() {
        return productRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public ProductResponse updateStock(Long id, StockUpdateRequest request) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ApplicationException("PRODUCT_NOT_FOUND", "Product not found: " + id));
        product.setStock(request.stock());
        Product saved = productRepository.save(product);
        return toResponse(saved);
    }

    private ProductResponse toResponse(Product product) {
        return new ProductResponse(
                product.getId(),
                product.getName(),
                product.getDescription(),
                product.getPrice(),
                product.getStock()
        );
    }
}
