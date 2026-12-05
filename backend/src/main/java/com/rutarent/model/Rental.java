package com.rutarent.model;

import com.rutarent.plan.RentalPlan;

import java.time.LocalDate;

public class Rental{
    private final String id;
    private final Customer customer;
    private final Vehicule vehicule; 
    private final RentalPeriod rentalPeriod;
    private RentalStatus status = RentalStatus.RESERVED;
    private final RentalPlan plan;
    private double finalAmount;
    private LocalDate returnDate;

    public Rental(String id, Customer customer, Vehicule vehicule,
                  RentalPeriod rentalPeriod, RentalPlan plan) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Rental id is required");
        }
        if (customer == null) {
            throw new IllegalArgumentException("Customer is required");
        }
        if (vehicule == null) {
            throw new IllegalArgumentException("Vehicle is required");
        }
        if (rentalPeriod == null) {
            throw new IllegalArgumentException("Rental period is required");
        }
        if (plan == null) {
            throw new IllegalArgumentException("Rental plan is required");
        }
        this.id = id;
        this.customer = customer;
        this.vehicule=vehicule;
        this.rentalPeriod=rentalPeriod;
        this.plan=plan;   
    }

    public static Rental restore(String id, Customer customer, Vehicule vehicule,
                                 RentalPeriod period, RentalPlan plan, RentalStatus status,
                                 LocalDate returnDate, double finalAmount) {
        Rental rental = new Rental(id, customer, vehicule, period, plan);
        rental.status = status;
        rental.returnDate = returnDate;
        rental.finalAmount = finalAmount;
        return rental;
    }

    public RentalPlan getPlan() {
        return plan;
    }

    public LocalDate getReturnDate() {
        return returnDate;
    }

    public String getId() {
        return id;
    }

    public Customer getCustomer(){
        return customer;
    }

    public Vehicule getVehicule(){
        return vehicule;
    }

    public void deliver(){
        if(status!=RentalStatus.RESERVED){
            throw new IllegalStateException("Solo se puede entregar un alquiler reservado.");
        }
        status=RentalStatus.ACTIVE;
    }

    public RentalStatus getStatus(){
        return status;
    }

    public RentalPeriod getRentalPeriod(){
        return rentalPeriod;
    }

    public double calculateAmount() {
        return plan.calculateAmount(rentalPeriod.getDays());
    }


    public void close(){
        close(rentalPeriod.getEndDate());
    }

    public void close(LocalDate actualReturnDate) {
        if(status != RentalStatus.ACTIVE){
            throw new IllegalStateException("Solo se puede devolver un alquiler activo.");
        }

        new RentalPeriod(rentalPeriod.getStartDate(), actualReturnDate);
        double amount = calculateAmount();
        if (!Double.isFinite(amount) || amount >= 1_000_000_000_000d) {
            throw new IllegalArgumentException("El importe final supera el máximo permitido.");
        }
        finalAmount = amount;
        returnDate = actualReturnDate;
        status = RentalStatus.CLOSED;

    }

    public double getFinalAmount(){
        if (status != RentalStatus.CLOSED){
            throw new IllegalStateException("Only a closed rental has a final amount");
        }
        return finalAmount;
    }

    

}
