package com.paystock.order.service;

import com.paystock.order.model.Product;
import com.paystock.order.repository.ProductRepository;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.DockerClientFactory;
import org.testcontainers.containers.PostgreSQLContainer;

import java.math.BigDecimal;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class StockConcurrencyTest {

    // Started lazily only when Docker is available; otherwise tests use the
    // external container coordinates from application-test.properties.
    static PostgreSQLContainer<?> postgres;

    @BeforeAll
    static void startContainerIfPossible() {
        if (dockerAvailable()) {
            postgres = new PostgreSQLContainer<>("postgres:16-alpine")
                    .withDatabaseName("testdb")
                    .withUsername("test")
                    .withPassword("test");
            postgres.start();
        }
    }

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        if (postgres != null && postgres.isRunning()) {
            registry.add("spring.datasource.url", postgres::getJdbcUrl);
            registry.add("spring.datasource.username", postgres::getUsername);
            registry.add("spring.datasource.password", postgres::getPassword);
            registry.add("spring.flyway.url", postgres::getJdbcUrl);
            registry.add("spring.flyway.user", postgres::getUsername);
            registry.add("spring.flyway.password", postgres::getPassword);
        }
    }

    @Autowired
    ProductRepository productRepository;

    private Long productId;

    @BeforeEach
    @Transactional
    void setUp() {
        Product product = new Product("LastItem", "Only 1 in stock", BigDecimal.TEN, 1);
        productId = productRepository.save(product).getId();
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void twoSimultaneousBuyers_exactlyOneSucceeds() throws InterruptedException {
        int threads = 2;
        CountDownLatch startGate = new CountDownLatch(1);
        CountDownLatch doneLatch = new CountDownLatch(threads);
        AtomicInteger successCount = new AtomicInteger();
        ExecutorService executor = Executors.newFixedThreadPool(threads);

        for (int i = 0; i < threads; i++) {
            executor.submit(() -> {
                try {
                    startGate.await();
                    if (productRepository.reserveStock(productId, 1) > 0) successCount.incrementAndGet();
                } catch (Exception ignored) {
                } finally {
                    doneLatch.countDown();
                }
            });
        }

        startGate.countDown();
        doneLatch.await();
        executor.shutdown();

        assertThat(successCount.get())
                .as("Exactly one buyer succeeds when only 1 item is in stock")
                .isEqualTo(1);
        assertThat(productRepository.findById(productId).orElseThrow().getStock()).isEqualTo(0);
    }

    private static boolean dockerAvailable() {
        try { DockerClientFactory.instance().client(); return true; } catch (Exception e) { return false; }
    }
}
