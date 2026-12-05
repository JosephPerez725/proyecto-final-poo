package com.rutarent.plan;

public abstract class RentalPlan{
    
    
    
    public final double calculateAmount(long days){
        if (days <= 0) {
            throw new IllegalArgumentException("Days must be positive");
        }

        return calculatePrice(days);
    
    } 

    protected abstract double calculatePrice(long days);
}



