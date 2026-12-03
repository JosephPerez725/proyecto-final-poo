package com.rutarent;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class JdbcCustomerRepository {
    private final JdbcTemplate jdbc;

    public JdbcCustomerRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void save(Customer customer) {
        jdbc.update(
            "INSERT INTO customers (id, name) VALUES (?, ?)",
            customer.getId(),
            customer.getName()
        );
    }
}