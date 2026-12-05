package com.rutarent;

import com.rutarent.model.Customer;
import com.rutarent.model.Rental;
import com.rutarent.model.RentalPeriod;
import com.rutarent.model.RentalStatus;
import com.rutarent.model.Vehicule;
import com.rutarent.plan.DailyPlan;
import com.rutarent.plan.WeeklyPlan;
import com.rutarent.repository.InMemoryRentalRepository;
import com.rutarent.service.RentalService;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RentalServiceTests {
    private final RentalService service = new RentalService(new InMemoryRentalRepository());
    private final Customer customer = new Customer("Cliente unitario", "C-TEST");
    private final Vehicule vehicle = new Vehicule("V-TEST");
    private final LocalDate start = LocalDate.of(2026, 12, 1);

    @Test
    void dailyPlanChargesTheContractedPeriodEvenWhenReturnedEarly() {
        Rental rental = service.reserve("R-1", customer, vehicle, period(0, 5), new DailyPlan(180.50));
        assertEquals(902.50, rental.calculateAmount());
        service.deliver("R-1");
        assertEquals(RentalStatus.ACTIVE, rental.getStatus());
        service.close("R-1", start.plusDays(2));
        assertEquals(RentalStatus.CLOSED, rental.getStatus());
        assertEquals(start.plusDays(2), rental.getReturnDate());
        assertEquals(902.50, rental.getFinalAmount());
        assertEquals(start.plusDays(5), rental.getRentalPeriod().getEndDate());
    }

    @Test
    void weeklyPlanDoesNotChargeAnotherWeekForLateReturn() {
        Rental rental = service.reserve("R-2", customer, vehicle, period(0, 7), new WeeklyPlan(1200));
        assertEquals(1200, rental.calculateAmount());
        assertThrows(IllegalStateException.class, () -> service.close("R-2", start.plusDays(8)));
        service.deliver("R-2");
        assertThrows(IllegalArgumentException.class, () -> service.close("R-2", start));
        assertEquals(RentalStatus.ACTIVE, rental.getStatus());
        service.close("R-2", start.plusDays(8));
        assertEquals(1200, rental.getFinalAmount());
        assertThrows(IllegalStateException.class, () -> service.close("R-2", start.plusDays(9)));
    }

    @Test
    void weeklyPlanChargesTwoContractedWeeksEvenWhenReturnedEarly() {
        Rental rental = service.reserve("R-WEEK", customer, vehicle, period(0, 8), new WeeklyPlan(1200));
        assertEquals(2400, rental.calculateAmount());
        service.deliver("R-WEEK");
        service.close("R-WEEK", start.plusDays(2));
        assertEquals(start.plusDays(2), rental.getReturnDate());
        assertEquals(2400, rental.getFinalAmount());
    }

    @Test
    void rejectsInvalidAndOverlappingDatesButAcceptsAdjacentReservations() {
        assertThrows(IllegalArgumentException.class, () -> period(3, 1));
        service.reserve("R-3", customer, vehicle, period(0, 3), new DailyPlan(200));
        assertThrows(IllegalStateException.class,
                () -> service.reserve("R-4", customer, vehicle, period(2, 4), new WeeklyPlan(1200)));
        assertEquals(RentalStatus.RESERVED,
                service.reserve("R-5", customer, vehicle, period(3, 5), new DailyPlan(200)).getStatus());
    }

    @Test
    void availabilityOnlyBlocksOverlappingReservedOrActiveRentalsOfTheSameVehicle() {
        assertTrue(service.isAvailable(vehicle, period(1, 4)));
        service.reserve("R-AVAILABLE", customer, vehicle, period(0, 5), new DailyPlan(200));
        assertFalse(service.isAvailable(vehicle, period(2, 4)));
        assertTrue(service.isAvailable(vehicle, period(5, 6)));
        assertTrue(service.isAvailable(new Vehicule("V-OTHER"), period(2, 4)));
        service.deliver("R-AVAILABLE");
        assertFalse(service.isAvailable(vehicle, period(2, 4)));
        service.close("R-AVAILABLE", start.plusDays(3));
        assertTrue(service.isAvailable(vehicle, period(2, 4)));
    }

    @Test
    void restoresClosedRentalWithStoredAmountAndDates() {
        Rental rental = Rental.restore("R-6", customer, vehicle, period(0, 3), new DailyPlan(200),
                RentalStatus.CLOSED, start.plusDays(5), 600);
        assertEquals(RentalStatus.CLOSED, rental.getStatus());
        assertEquals(start.plusDays(5), rental.getReturnDate());
        assertEquals(600, rental.getFinalAmount());
    }

    private RentalPeriod period(int from, int to) {
        return new RentalPeriod(start.plusDays(from), start.plusDays(to));
    }
}
