package portfolio.ticketplay.client;

// Toss 결제 승인 응답에서 실제로 쓰이는 필드만 담는다 (method, approvedAt)
public record TossPaymentConfirmResult(String method, String approvedAt) {
}
