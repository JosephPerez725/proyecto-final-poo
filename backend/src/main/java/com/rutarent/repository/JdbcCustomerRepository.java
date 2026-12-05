package com.rutarent.repository;

import com.rutarent.model.Customer;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class JdbcCustomerRepository {
    private final JdbcTemplate jdbc;

    public JdbcCustomerRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Customer> findAll() {
        return jdbc.query("SELECT id, name FROM rutarent.customers ORDER BY name, id",
                (row, index) -> new Customer(row.getString("name"), row.getString("id")));
    }

    public Customer findById(String id) {
        return jdbc.query("SELECT id, name FROM rutarent.customers WHERE id = ?",
                (row, index) -> new Customer(row.getString("name"), row.getString("id")), id)
                .stream().findFirst().orElseThrow(() -> new IllegalArgumentException("El cliente no existe."));
    }

    public void save(Customer customer) {
        jdbc.update(
            "INSERT INTO rutarent.customers (id, name) VALUES (?, ?)",
            customer.getId(),
            customer.getName()
        );
    }
}
