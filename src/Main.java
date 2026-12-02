public class Main {
    public static void main(String[] args) {
        InMemoryRentalRepository repository = new InMemoryRentalRepository();
        RentalService service = new RentalService(repository);
        ConsoleApp app = new ConsoleApp(service);
        app.run();
    }
}
