package portfolio.ticketplay.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.time.Duration;

@Configuration
public class RestClientConfig {

    @Value("${toss.payments.connect-timeout-ms:3000}")
    private long connectTimeoutMs;

    @Value("${toss.payments.read-timeout-ms:5000}")
    private long readTimeoutMs;

    // Toss 승인 API 호출용 RestClient. mock 여부와 무관하게 항상 타임아웃을 둬서,
    // 운영에서 Toss 응답이 느려져도 스레드/커넥션이 무한정 걸리지 않도록 한다.
    @Bean
    public RestClient tossRestClient() {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofMillis(connectTimeoutMs))
                .build();

        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(Duration.ofMillis(readTimeoutMs));

        return RestClient.builder()
                .requestFactory(requestFactory)
                .build();
    }
}
