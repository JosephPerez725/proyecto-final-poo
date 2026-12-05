package com.rutarent.plan;

public class DailyPlan extends RentalPlan{

    private final double dailyRate;

    public DailyPlan(double dailyRate){
        if (dailyRate<=0){
            throw new IllegalArgumentException("Daily rate must be positive");
        }
        this.dailyRate=dailyRate;
    }

    public double getRate() {
        return dailyRate;
    }

    @Override
    protected double calculatePrice(long days) {
        return dailyRate*days;
    }



} 