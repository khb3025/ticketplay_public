package portfolio.ticketplay.client;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;

@Slf4j
@Component
@ConditionalOnProperty(name = "toss.payments.mock-enabled", havingValue = "false", matchIfMissing = true)
public class TossPaymentClientImpl implements TossPaymentClient {

    private final RestClient tossRestClient;

    @Value("${toss.payments.secret-key}")
    private String secretKey;

    @Value("${toss.payments.confirm-url}")
    private String confirmUrl;

    public TossPaymentClientImpl(@Qualifier("tossRestClient") RestClient tossRestClient) {
        this.tossRestClient = tossRestClient;
    }

    @Override
    @SuppressWarnings("unchecked")
    public TossPaymentConfirmResult confirm(String paymentKey, String orderId, Integer amount) {
        String credentials = Base64.getEncoder()
                .encodeToString((secretKey + ":").getBytes(StandardCharsets.UTF_8));

        Map<String, Object> body = tossRestClient.post()
                .uri(confirmUrl)
                .header(HttpHeaders.AUTHORIZATION, "Basic " + credentials)
                .header("Idempotency-Key", orderId)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of(
                        "paymentKey", paymentKey,
                        "orderId", orderId,
                        "amount", amount
                ))
                .retrieve()
                .body(Map.class);

        return new TossPaymentConfirmResult(
                (String) body.get("method"),
                (String) body.get("approvedAt")
        );
    }
}
