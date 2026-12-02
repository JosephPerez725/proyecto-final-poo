import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Scanner;

public class ConsoleApp {
    private static final double DAILY_RATE = 100;
    private static final double WEEKLY_RATE = 600;

    private final RentalService service;
    private final Scanner scanner = new Scanner(System.in);

    private boolean endOfInput;

    public ConsoleApp(RentalService service) {
        if (service == null) {
            throw new IllegalArgumentException("Rental service is required");
        }
        this.service = service;
    }

    public void run() {
        while (!endOfInput) {
            showMenu();
            try {
                String option = readRequired("Opción");
                if (option == null || option.equals("0")) {
                    return;
                } else if (option.equals("1")) {
                    reserve();
                } else if (option.equals("2")) {
                    listRentals();
                } else if (option.equals("3")) {
                    deliver();
                } else if (option.equals("4")) {
                    close();
                } else {
                    System.out.println("Opción inválida.");
                }
            } catch (IllegalArgumentException exception) {
                System.out.println("Error: " + exception.getMessage());
            } catch (IllegalStateException exception) {
                System.out.println("Error: " + exception.getMessage());
            }
        }
    }

    private void showMenu() {
        System.out.println("1. Reservar");
        System.out.println("2. Listar alquileres");
        System.out.println("3. Registrar entrega");
        System.out.println("4. Registrar devolución");
        System.out.println("0. Salir");
    }

    private void reserve() {
        String id = readRequired("Identificador del alquiler");
        if (id == null) {
            return;
        }
        String customerName = readRequired("Nombre del cliente");
        if (customerName == null) {
            return;
        }
        String customerId = readRequired("Identificador del cliente");
        if (customerId == null) {
            return;
        }
        Customer customer = new Customer(customerName, customerId);
        String vehicleId = readRequired("Identificador del vehículo");
        if (vehicleId == null) {
            return;
        }
        Vehicule vehicule = new Vehicule(vehicleId);
        LocalDate start = readDate("Fecha inicial (YYYY-MM-DD)");
        if (start == null) {
            return;
        }
        LocalDate end = readDate("Fecha final (YYYY-MM-DD)");
        if (end == null) {
            return;
        }
        RentalPeriod period = new RentalPeriod(start, end);
        RentalPlan plan = readPlan();
        if (plan == null) {
            return;
        }

        Rental rental = service.reserve(id, customer, vehicule, period, plan);
        System.out.println("Reserva registrada: " + rental.getId());
    }

    private void listRentals() {
        List<Rental> rentals = service.getRentals();
        if (rentals.isEmpty()) {
            System.out.println("No hay alquileres registrados.");
            return;
        }

        for (Rental rental : rentals) {
            Customer customer = rental.getCustomer();
            RentalPeriod period = rental.getRentalPeriod();
            System.out.println(rental.getId() + " | Cliente: " + customer.getName()
                    + " (" + customer.getId() + ") | Vehículo: " + rental.getVehicule().getId()
                    + " | " + period.getStartDate() + " a " + period.getEndDate()
                    + " | Estado: " + rental.getStatus());
            if (rental.getStatus() == RentalStatus.CLOSED) {
                System.out.println("Importe final: " + rental.getFinalAmount());
            }
        }
    }

    private void deliver() {
        String id = readRequired("Identificador del alquiler");
        if (id == null) {
            return;
        }
        service.deliver(id);
        System.out.println("Entrega registrada: " + id);
    }

    private void close() {
        String id = readRequired("Identificador del alquiler");
        if (id == null) {
            return;
        }
        service.close(id);
        System.out.println("Devolución registrada: " + id);
    }

    private RentalPlan readPlan() {
        String option = readRequired("Plan (1. Diario, 2. Semanal)");
        if (option == null) {
            return null;
        } else if (option.equals("1")) {
            return new DailyPlan(DAILY_RATE);
        } else if (option.equals("2")) {
            return new WeeklyPlan(WEEKLY_RATE);
        } else {
            throw new IllegalArgumentException("Elige 1 para diario o 2 para semanal.");
        }
    }

    private LocalDate readDate(String prompt) {
        String value = readRequired(prompt);
        if (value == null) {
            return null;
        }
        if (value.length() != 10) {
            throw new IllegalArgumentException("Usa el formato YYYY-MM-DD: " + value);
        }
        try {
            return LocalDate.parse(value);
        } catch (DateTimeParseException exception) {
            throw new IllegalArgumentException("Fecha inválida: " + value, exception);
        }
    }

    private String readRequired(String prompt) {
        System.out.print(prompt + ": ");
        boolean hasLine = scanner.hasNextLine();
        if (scanner.ioException() != null) {
            endOfInput = true;
            throw new IllegalStateException("No se pudo leer la entrada.", scanner.ioException());
        }
        if (!hasLine) {
            endOfInput = true;
            return null;
        }
        String value = scanner.nextLine().strip();
        if (value.isEmpty()) {
            throw new IllegalArgumentException("Campo obligatorio: " + prompt);
        }
        return value;
    }
}
