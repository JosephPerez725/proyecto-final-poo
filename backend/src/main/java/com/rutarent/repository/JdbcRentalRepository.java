package com.rutarent.repository;

import com.rutarent.model.Customer;
import com.rutarent.model.Rental;
import com.rutarent.model.RentalPeriod;
import com.rutarent.model.RentalStatus;
import com.rutarent.model.Vehicule;
import com.rutarent.plan.PlanType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

@Repository
public class JdbcRentalRepository implements RentalRepository {
    private static final String SELECT = """
            SELECT r.*, c.name AS customer_name
            FROM rutarent.rentals r
            JOIN rutarent.customers c ON c.id = r.customer_id
            """;

    private final JdbcTemplate jdbc;

    public JdbcRentalRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public String nextId() {
        return jdbc.queryForObject("SELECT 'R-' || nextval('rutarent.rental_id_seq')", String.class);
    }

    @Override
    public void save(Rental rental) {
        if (rental.getStatus() == RentalStatus.RESERVED) {
            jdbc.update("""
                    INSERT INTO rutarent.rentals
                        (id, customer_id, vehicle_id, start_date, end_date, plan_type, rate)
                    VALUES (?, ?, ?, ?, ?, ?, ?)
                    """, rental.getId(), rental.getCustomer().getId(), rental.getVehicule().getId(),
                    rental.getRentalPeriod().getStartDate(), rental.getRentalPeriod().getEndDate(),
                    PlanType.of(rental.getPlan()).name(), BigDecimal.valueOf(PlanType.rateOf(rental.getPlan())));
            return;
        }

        int updated = switch (rental.getStatus()) {
            case ACTIVE -> jdbc.update("""
                    UPDATE rutarent.rentals SET status = 'ACTIVE' WHERE id = ? AND status = 'RESERVED'
                    """, rental.getId());
            case CLOSED -> jdbc.update("""
                    UPDATE rutarent.rentals SET status = 'CLOSED', return_date = ?, final_amount = ?
                    WHERE id = ? AND status = 'ACTIVE'
                    """, rental.getReturnDate(), BigDecimal.valueOf(rental.getFinalAmount())
                    .setScale(2, RoundingMode.HALF_UP), rental.getId());
            case RESERVED -> throw new IllegalStateException("La reserva ya está registrada.");
        };
        if (updated != 1) {
            throw new IllegalStateException("El estado del alquiler cambió. Actualiza la lista e inténtalo de nuevo.");
        }
    }

    @Override
    public Rental findById(String id) {
        return jdbc.query(SELECT + "WHERE r.id = ?", this::read, id).stream().findFirst().orElse(null);
    }

    @Override
    public List<Rental> findAll() {
        return jdbc.query(SELECT + "ORDER BY r.start_date DESC, r.id DESC", this::read);
    }

    private Rental read(ResultSet row, int index) throws SQLException {
        return Rental.restore(row.getString("id"),
                new Customer(row.getString("customer_name"), row.getString("customer_id")),
                new Vehicule(row.getString("vehicle_id")),
                new RentalPeriod(row.getObject("start_date", LocalDate.class),
                        row.getObject("end_date", LocalDate.class)),
                PlanType.valueOf(row.getString("plan_type")).create(row.getDouble("rate")),
                RentalStatus.valueOf(row.getString("status")),
                row.getObject("return_date", LocalDate.class), row.getDouble("final_amount"));
    }
}
