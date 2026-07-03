package com.demo.productservice.repository;

import com.demo.productservice.model.Product;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.*;

@Repository
public class ProductRepository {

    private final Map<Long, Product> store = new HashMap<>();

    public ProductRepository() {
        // Seed some demo data
        store.put(1L, Product.builder()
                .id(1L).name("Laptop").description("High-performance laptop")
                .price(new BigDecimal("999.99")).stockQuantity(50).build());
        store.put(2L, Product.builder()
                .id(2L).name("Smartphone").description("Latest model smartphone")
                .price(new BigDecimal("699.99")).stockQuantity(120).build());
        store.put(3L, Product.builder()
                .id(3L).name("Headphones").description("Noise-cancelling headphones")
                .price(new BigDecimal("199.99")).stockQuantity(200).build());
    }

    public List<Product> findAll() {
        return new ArrayList<>(store.values());
    }

    public Optional<Product> findById(Long id) {
        return Optional.ofNullable(store.get(id));
    }

    public Product save(Product product) {
        if (product.getId() == null) {
            product.setId((long) (store.size() + 1));
        }
        store.put(product.getId(), product);
        return product;
    }

    public void deleteById(Long id) {
        store.remove(id);
    }
}
