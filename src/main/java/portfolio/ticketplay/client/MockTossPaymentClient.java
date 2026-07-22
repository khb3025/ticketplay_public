package portfolio.ticketplay.client;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import java.time.OffsetDateTime;
import java.util.List;

// 부하테스트 전용 - 실제 Toss 서버를 호출하지 않고 항상 승인 성공으로 처리한다.
// toss.payments.mock-enabled=true 로만 활성화되며, 요청 파라미터(paymentKey 등)로는 절대 분기하지 않는다.
@Slf4j
@Component
@ConditionalOnProperty(name = "toss.payments.mock-enabled", havingValue = "true")
public class MockTossPaymentClient implements TossPaymentClient {

    public MockTossPaymentClient(Environment environment) {
        if (List.of(environment.getActiveProfiles()).contains("prod")) {
            throw new IllegalStateException(
                    "toss.payments.mock-enabled=true는 prod 프로파일에서 사용할 수 없습니다.");
        }
    }

    @Override
    public TossPaymentConfirmResult confirm(String paymentKey, String orderId, Integer amount) {
        log.warn("[MOCK] Toss 결제 승인 우회 - orderId={}, amount={}", orderId, amount);
        return new TossPaymentConfirmResult("카드", OffsetDateTime.now().toString());
    }
}
