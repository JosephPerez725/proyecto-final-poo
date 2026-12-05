package com.rutarent.repository;

import com.rutarent.model.Vehicule;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class JdbcVehicleRepository {
    public record VehicleDetails(String id, String name, String plate) {}

    private final JdbcTemplate jdbc;

    public JdbcVehicleRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<VehicleDetails> findAll() {
        return jdbc.query("SELECT id, name, plate FROM rutarent.vehicles ORDER BY name, id",
                (row, index) -> new VehicleDetails(row.getString("id"), row.getString("name"),
                        row.getString("plate")));
    }

    public void save(VehicleDetails vehicle) {
        jdbc.update("INSERT INTO rutarent.vehicles (id, name, plate) VALUES (?, ?, ?)",
                vehicle.id(), vehicle.name(), vehicle.plate());
    }

    public Vehicule findById(String id) {
        return jdbc.query("SELECT id FROM rutarent.vehicles WHERE id = ?",
                (row, index) -> new Vehicule(row.getString("id")), id)
                .stream().findFirst().orElseThrow(() -> new IllegalArgumentException("El vehículo no existe."));
    }
}
