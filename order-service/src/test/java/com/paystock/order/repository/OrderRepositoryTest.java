package com.paystock.order.repository;

import com.paystock.order.model.Order;
import com.paystock.order.model.OrderStatus;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.DockerClientFactory;
import org.testcontainers.containers.PostgreSQLContainer;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class OrderRepositoryTest {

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
    OrderRepository orderRepository;

    @Test
    void saveAndFindById() {
        Order order = new Order("customer-42", OrderStatus.PENDING, new BigDecimal("49.99"));
        Order saved = orderRepository.save(order);
        Optional<Order> found = orderRepository.findById(saved.getId());
        assertThat(found).isPresent();
        assertThat(found.get().getCustomerId()).isEqualTo("customer-42");
        assertThat(found.get().getStatus()).isEqualTo(OrderStatus.PENDING);
    }

    @Test
    void findByCustomerId_returnsPaged() {
        orderRepository.save(new Order("customer-X", OrderStatus.PENDING, BigDecimal.ONE));
        orderRepository.save(new Order("customer-X", OrderStatus.CONFIRMED, BigDecimal.TEN));
        orderRepository.save(new Order("customer-Y", OrderStatus.PENDING, BigDecimal.ONE));
        Page<Order> page = orderRepository.findByCustomerId("customer-X", PageRequest.of(0, 10));
        assertThat(page.getTotalElements()).isGreaterThanOrEqualTo(2);
        assertThat(page.getContent()).allMatch(o -> o.getCustomerId().equals("customer-X"));
    }

    @Test
    void findByStatus_filtersByStatus() {
        orderRepository.save(new Order("customer-Z", OrderStatus.CONFIRMED, BigDecimal.TEN));
        Page<Order> confirmed = orderRepository.findByStatus(OrderStatus.CONFIRMED, PageRequest.of(0, 10));
        assertThat(confirmed.getContent()).allMatch(o -> o.getStatus() == OrderStatus.CONFIRMED);
    }

    private static boolean dockerAvailable() {
        try { DockerClientFactory.instance().client(); return true; } catch (Exception e) { return false; }
    }
}
