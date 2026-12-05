package com.rutarent.plan;

public class WeeklyPlan extends RentalPlan{
    
    private final double weeklyRate;
    private static final int DAYS_PER_WEEK = 7;

    public WeeklyPlan(double weeklyRate){
        if(weeklyRate<=0){
            throw new IllegalArgumentException("Weekly rate must be positive");
        }
        this.weeklyRate=weeklyRate; 
    }

    public double getRate() {
        return weeklyRate;
    }

    @Override
    protected double calculatePrice(long days) {

        long weeks = days / DAYS_PER_WEEK;

        if (days % DAYS_PER_WEEK != 0) {
            weeks = weeks + 1;
        }

        return weeks * weeklyRate;
    }

}