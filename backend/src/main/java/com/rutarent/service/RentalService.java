package com.rutarent.service;

import com.rutarent.model.Customer;
import com.rutarent.model.Rental;
import com.rutarent.model.RentalPeriod;
import com.rutarent.model.RentalStatus;
import com.rutarent.model.Vehicule;
import com.rutarent.plan.RentalPlan;
import com.rutarent.repository.RentalRepository;

import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

@Service
public class RentalService {
    private final RentalRepository repository;

    public RentalService(RentalRepository repository) {
        if (repository == null) {
            throw new IllegalArgumentException("Rental repository is required");
        }
        this.repository = repository;
    }

    public Rental reserve(String id, Customer customer, Vehicule vehicule,
                          RentalPeriod rentalPeriod, RentalPlan plan) {
        Rental rental = new Rental(id, customer, vehicule, rentalPeriod, plan);

        if (repository.findById(id) != null) {
            throw new IllegalArgumentException("Rental id already exists: " + id);
        }

        if (!isAvailable(vehicule, rentalPeriod)) {
            throw new IllegalStateException(
                    "El vehículo ya está reservado en esas fechas: " + vehicule.getId());
        }

        repository.save(rental);
        return rental;
    }

    public boolean isAvailable(Vehicule vehicule, RentalPeriod period) {
        if (vehicule == null || period == null) {
            throw new IllegalArgumentException("Indica un vehículo y un período válido.");
        }
        for (Rental existing : repository.findAll()) {
            RentalStatus status = existing.getStatus();
            if ((status == RentalStatus.RESERVED || status == RentalStatus.ACTIVE)
                    && existing.getVehicule().getId().equals(vehicule.getId())
                    && existing.getRentalPeriod().overlaps(period)) {
                return false;
            }
        }
        return true;
    }

    public Rental getById(String id) {
        Rental rental = repository.findById(id);
        if (rental == null) {
            throw new IllegalArgumentException("No se encontró el alquiler: " + id);
        }
        return rental;
    }

    public List<Rental> getRentals() {
        return repository.findAll();
    }

    public void deliver(String id) {
        Rental rental = getById(id);
        rental.deliver();
        repository.save(rental);
    }

    public void close(String id, LocalDate returnDate) {
        Rental rental = getById(id);
        rental.close(returnDate);
        repository.save(rental);
    }

    public void close(String id) {
        Rental rental = getById(id);
        rental.close();
        repository.save(rental);
    }
}
