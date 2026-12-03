package com.rutarent;

import java.util.List;

public interface RentalRepository {
    void save(Rental rental);

    Rental findById(String id);

    List<Rental> findAll();
}
