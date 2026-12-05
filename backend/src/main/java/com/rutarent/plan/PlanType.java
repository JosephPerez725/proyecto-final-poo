package com.rutarent.plan;

public enum PlanType {
    DAILY, WEEKLY;

    public RentalPlan create(double rate) {
        return switch (this) {
            case DAILY -> new DailyPlan(rate);
            case WEEKLY -> new WeeklyPlan(rate);
        };
    }

    public static PlanType of(RentalPlan plan) {
        return switch (plan) {
            case DailyPlan daily -> DAILY;
            case WeeklyPlan weekly -> WEEKLY;
            default -> throw new IllegalArgumentException("Selecciona un plan diario o semanal.");
        };
    }

    public static double rateOf(RentalPlan plan) {
        return switch (plan) {
            case DailyPlan daily -> daily.getRate();
            case WeeklyPlan weekly -> weekly.getRate();
            default -> throw new IllegalArgumentException("Selecciona un plan diario o semanal.");
        };
    }
}
