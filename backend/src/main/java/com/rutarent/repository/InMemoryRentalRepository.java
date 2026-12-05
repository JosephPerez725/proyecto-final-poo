package com.rutarent.repository;

import com.rutarent.model.Rental;

import java.util.ArrayList;
import java.util.List;

public class InMemoryRentalRepository implements RentalRepository {
    private final List<Rental> rentals = new ArrayList<>();

    @Override
    public void save(Rental rental) {
        if (rental == null) {
            throw new IllegalArgumentException("Rental is required");
        }

        int index = indexOfId(rental.getId());
        if (index >= 0) {
            rentals.set(index, rental);
        } else {
            rentals.add(rental);
        }
    }

    @Override
    public Rental findById(String id) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Rental id is required");
        }

        int index = indexOfId(id);
        if (index >= 0) {
            return rentals.get(index);
        } else {
            return null;
        }
    }

    @Override
    public List<Rental> findAll() {
        return new ArrayList<>(rentals);
    }

    private int indexOfId(String id) {
        for (int index = 0; index < rentals.size(); index++) {
            if (rentals.get(index).getId().equals(id)) {
                return index;
            }
        }
        return -1;
    }
}
