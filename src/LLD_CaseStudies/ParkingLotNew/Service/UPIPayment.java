package LLD_CaseStudies.ParkingLotNew.Service;

public class UPIPayment implements PaymentMethodStrategy{
    @Override
    public String pay(double amount) {
        return "UPI payment";
    }
}
