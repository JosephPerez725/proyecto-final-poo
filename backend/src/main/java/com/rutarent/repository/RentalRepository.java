package com.rutarent.repository;

import com.rutarent.model.Rental;

import java.util.List;

public interface RentalRepository {
    void save(Rental rental);

    Rental findById(String id);

    List<Rental> findAll();
}
