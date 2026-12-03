package com.rutarent;

import java.util.List;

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

        for (Rental existing : repository.findAll()) {
            RentalStatus status = existing.getStatus();
            if ((status == RentalStatus.RESERVED || status == RentalStatus.ACTIVE)
                    && existing.getVehicule().getId().equals(vehicule.getId())
                    && existing.getRentalPeriod().overlaps(rentalPeriod)) {
                throw new IllegalStateException(
                        "Vehicle already booked for this period: " + vehicule.getId());
            }
        }

        repository.save(rental);
        return rental;
    }

    public Rental getById(String id) {
        Rental rental = repository.findById(id);
        if (rental == null) {
            throw new IllegalArgumentException("Rental not found: " + id);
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

    public void close(String id) {
        Rental rental = getById(id);
        rental.close();
        repository.save(rental);
    }
}
