package com.rutarent.web;

import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.sql.SQLException;
import java.util.Map;

@RestControllerAdvice
public class ApiErrors {
    @ExceptionHandler(IllegalArgumentException.class)
    ResponseEntity<Map<String, String>> invalid(IllegalArgumentException error) {
        return response(HttpStatus.BAD_REQUEST, error.getMessage());
    }

    @ExceptionHandler(IllegalStateException.class)
    ResponseEntity<Map<String, String>> conflict(IllegalStateException error) {
        return response(HttpStatus.CONFLICT, error.getMessage());
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<Map<String, String>> unreadable() {
        return response(HttpStatus.BAD_REQUEST, "Revisa el formato de las fechas, el plan y la tarifa.");
    }

    @ExceptionHandler(DataAccessException.class)
    ResponseEntity<Map<String, String>> database(DataAccessException error) {
        Throwable cause = error.getMostSpecificCause();
        if (cause instanceof SQLException sql) {
            if ("23P01".equals(sql.getSQLState())) {
                return response(HttpStatus.CONFLICT, "El vehículo ya está reservado en esas fechas.");
            }
            if ("23503".equals(sql.getSQLState())) {
                return response(HttpStatus.CONFLICT, "El cliente o vehículo ya no está disponible.");
            }
            if ("23505".equals(sql.getSQLState())) {
                return response(HttpStatus.CONFLICT, "Ese identificador o placa ya está registrado.");
            }
        }
        return response(HttpStatus.SERVICE_UNAVAILABLE,
                "No se pudo completar la operación en PostgreSQL. Comprueba la conexión y el esquema.");
    }

    private ResponseEntity<Map<String, String>> response(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(Map.of("message", message));
    }
}
