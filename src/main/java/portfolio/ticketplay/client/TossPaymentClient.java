package portfolio.ticketplay.client;

public interface TossPaymentClient {

    TossPaymentConfirmResult confirm(String paymentKey, String orderId, Integer amount);
}
