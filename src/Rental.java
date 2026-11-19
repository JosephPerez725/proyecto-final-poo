public class Rental{
    private final Customer customer;
    private final Vehicule vehicule; 
    private final RentalPeriod rentalPeriod;
    private RentalStatus status = RentalStatus.RESERVED;
    private final RentalPlan plan;
    private double finalAmount;

    public Rental(Customer customer,Vehicule vehicule, RentalPeriod rentalPeriod, RentalPlan plan){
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
        this.customer = customer;
        this.vehicule=vehicule;
        this.rentalPeriod=rentalPeriod;
        this.plan=plan;   
    }

    public Customer getCustomer(){
        return customer;
    }

    public Vehicule getVehicule(){
        return vehicule;
    }

    public void deliver(){
        if(status!=RentalStatus.RESERVED){
            throw new IllegalStateException("Only a reserved  rental can be delivered");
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
        if(status != RentalStatus.ACTIVE){
            throw new IllegalStateException("Only an active rental can be closed");
        }

        finalAmount = calculateAmount();
        status = RentalStatus.CLOSED;

    }

    public double getFinalAmount(){
        if (status != RentalStatus.CLOSED){
            throw new IllegalStateException("Only a closed rental has a final amount");
        }
        return finalAmount;
    }

    

}