package com.rutarent.web;

import com.rutarent.model.Customer;
import com.rutarent.model.Rental;
import com.rutarent.model.RentalPeriod;
import com.rutarent.model.RentalStatus;
import com.rutarent.model.Vehicule;
import com.rutarent.plan.PlanType;
import com.rutarent.repository.JdbcCustomerRepository;
import com.rutarent.repository.JdbcRentalRepository;
import com.rutarent.repository.JdbcVehicleRepository;
import com.rutarent.service.RentalService;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class RentalController {
    public record NewCustomer(String id, String name) {}
    public record NewVehicle(String id, String name, String plate) {}
    public record Reservation(String customerId, String vehicleId, LocalDate startDate,
                              LocalDate endDate, PlanType plan, BigDecimal rate) {}
    public record ReturnRequest(LocalDate returnDate) {}
    public record RentalView(String id, String customerId, String vehicleId, LocalDate startDate,
                             LocalDate endDate, PlanType plan, double rate, RentalStatus status,
                             BigDecimal amount, LocalDate returnDate) {
        static RentalView from(Rental rental) {
            double amount = rental.getStatus() == RentalStatus.CLOSED
                    ? rental.getFinalAmount() : rental.calculateAmount();
            return new RentalView(rental.getId(), rental.getCustomer().getId(), rental.getVehicule().getId(),
                    rental.getRentalPeriod().getStartDate(), rental.getRentalPeriod().getEndDate(),
                    PlanType.of(rental.getPlan()), PlanType.rateOf(rental.getPlan()), rental.getStatus(),
                    BigDecimal.valueOf(amount).setScale(2, RoundingMode.HALF_UP), rental.getReturnDate());
        }
    }

    private final RentalService service;
    private final JdbcRentalRepository rentals;
    private final JdbcCustomerRepository customers;
    private final JdbcVehicleRepository vehicles;
    private final JdbcTemplate jdbc;

    public RentalController(RentalService service, JdbcRentalRepository rentals,
                            JdbcCustomerRepository customers, JdbcVehicleRepository vehicles,
                            JdbcTemplate jdbc) {
        this.service = service;
        this.rentals = rentals;
        this.customers = customers;
        this.vehicles = vehicles;
        this.jdbc = jdbc;
    }

    @GetMapping("/health")
    public Map<String, Object> health() {
        jdbc.queryForObject("SELECT 1", Integer.class);
        return Map.of("status", "ok", "database", true, "domainConnected", true);
    }

    @GetMapping("/customers")
    public List<Customer> customers() {
        return customers.findAll();
    }

    @PostMapping("/customers")
    @ResponseStatus(HttpStatus.CREATED)
    public Customer createCustomer(@RequestBody NewCustomer request) {
        if (request == null) {
            throw new IllegalArgumentException("Indica los datos del cliente.");
        }
        Customer customer = new Customer(required(request.name(), "Indica el nombre del cliente."),
                required(request.id(), "Indica el identificador del cliente."));
        customers.save(customer);
        return customer;
    }

    @GetMapping("/vehicles")
    public List<JdbcVehicleRepository.VehicleDetails> vehicles() {
        return vehicles.findAll();
    }

    @GetMapping("/vehicles/{id}/availability")
    public Map<String, Boolean> availability(@PathVariable String id,
                                             @RequestParam LocalDate startDate,
                                             @RequestParam LocalDate endDate) {
        checkDate(startDate, "Indica una fecha de retiro válida.");
        checkDate(endDate, "Indica una fecha de devolución válida.");
        Vehicule vehicle = vehicles.findById(id);
        return Map.of("available", service.isAvailable(vehicle, new RentalPeriod(startDate, endDate)));
    }

    @PostMapping("/vehicles")
    @ResponseStatus(HttpStatus.CREATED)
    public JdbcVehicleRepository.VehicleDetails createVehicle(@RequestBody NewVehicle request) {
        if (request == null) {
            throw new IllegalArgumentException("Indica los datos del vehículo.");
        }
        JdbcVehicleRepository.VehicleDetails vehicle = new JdbcVehicleRepository.VehicleDetails(
                required(request.id(), "Indica el identificador del vehículo."),
                required(request.name(), "Indica el modelo del vehículo."),
                required(request.plate(), "Indica la placa del vehículo."));
        vehicles.save(vehicle);
        return vehicle;
    }

    @GetMapping("/rentals")
    public List<RentalView> rentals() {
        return service.getRentals().stream().map(RentalView::from).toList();
    }

    @PostMapping("/rentals")
    @ResponseStatus(HttpStatus.CREATED)
    public RentalView reserve(@RequestBody Reservation request) {
        if (request == null) {
            throw new IllegalArgumentException("Indica los datos de la reserva.");
        }
        if (request.customerId() == null || request.customerId().isBlank()) {
            throw new IllegalArgumentException("Selecciona un cliente.");
        }
        if (request.vehicleId() == null || request.vehicleId().isBlank()) {
            throw new IllegalArgumentException("Selecciona un vehículo.");
        }
        if (request.plan() == null) {
            throw new IllegalArgumentException("Selecciona un plan diario o semanal.");
        }
        BigDecimal rate = request.rate();
        if (rate == null || rate.signum() <= 0 || rate.stripTrailingZeros().scale() > 2
                || rate.compareTo(new BigDecimal("10000000000")) >= 0) {
            throw new IllegalArgumentException("Indica una tarifa entre 0,01 y 9.999.999.999,99 con hasta dos decimales.");
        }
        checkDate(request.startDate(), "Indica una fecha de retiro válida.");
        checkDate(request.endDate(), "Indica una fecha de devolución programada válida.");
        RentalPeriod period = new RentalPeriod(request.startDate(), request.endDate());
        Customer customer = customers.findById(request.customerId());
        Vehicule vehicle = vehicles.findById(request.vehicleId());
        return RentalView.from(service.reserve(rentals.nextId(), customer, vehicle, period,
                request.plan().create(rate.doubleValue())));
    }

    @PostMapping("/rentals/{id}/deliver")
    public RentalView deliver(@PathVariable String id) {
        service.deliver(id);
        return RentalView.from(service.getById(id));
    }

    @PostMapping("/rentals/{id}/return")
    public RentalView close(@PathVariable String id, @RequestBody ReturnRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Indica la fecha real de devolución.");
        }
        checkDate(request.returnDate(), "Indica una fecha real de devolución válida.");
        service.close(id, request.returnDate());
        return RentalView.from(service.getById(id));
    }

    private void checkDate(LocalDate date, String message) {
        if (date == null || date.getYear() < 1 || date.getYear() > 9999) {
            throw new IllegalArgumentException(message);
        }
    }

    private String required(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(message);
        }
        return value.trim();
    }
}
